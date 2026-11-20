package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ImportacionProductosDto;
import org.example.erikiosco.DTO.ResultadoImportacionDto;
import org.example.erikiosco.DTO.ResultadoImportacionDto.Accion;
import org.example.erikiosco.DTO.ResultadoImportacionDto.FilaResultado;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.ProveedoresRepository;
import org.example.erikiosco.services.ImportacionProductosService;
import org.example.erikiosco.util.NumeroDePlanilla;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Alta y actualización de productos desde una planilla. Cada fila se busca por código de barras
 * (o por nombre si no trae código): si existe se actualiza, si no se da de alta.
 * En los productos existentes, las celdas vacías no cambian nada y el stock no se toca
 * (el stock se mueve con compras y ventas); en los nuevos, el stock de la planilla es el inicial.
 * Se aplica todo o nada: si alguna fila tiene errores no se importa ninguna.
 */
@Service
@RequiredArgsConstructor
public class ImportacionProductosServiceImpl implements ImportacionProductosService {

    private final ProductosRepository productosRepository;
    private final ProveedoresRepository proveedoresRepository;
    private final AuditoriaService auditoria;

    @Override
    @Transactional(readOnly = true)
    public ResultadoImportacionDto vistaPrevia(ImportacionProductosDto pedido) {
        return resultado(analizar(pedido), false);
    }

    @Override
    @Transactional
    public ResultadoImportacionDto aplicar(ImportacionProductosDto pedido) {
        List<Plan> planes = analizar(pedido);
        long conErrores = planes.stream().filter(p -> !p.errores.isEmpty()).count();
        if (conErrores > 0) {
            throw new BusinessException("Hay " + conErrores + " filas con errores: corregí el archivo y volvé a probar. No se importó nada.");
        }
        for (Plan plan : planes) {
            ProductoEntity p = plan.existente != null ? plan.existente : nuevoProducto();
            plan.aplicarA(p);
            if (plan.existente == null) {
                productosRepository.save(p);
            }
            plan.productoId = p.getId();
        }
        productosRepository.flush();
        ResultadoImportacionDto r = resultado(planes, true);
        auditoria.registrar("IMPORTAR_PRODUCTOS", "Producto", null,
                r.altas() + " productos nuevos y " + r.actualizaciones() + " actualizados desde una planilla");
        return r;
    }

    private List<Plan> analizar(ImportacionProductosDto pedido) {
        List<ProductoEntity> productos = productosRepository.findAll();
        Map<String, ProductoEntity> porCodigo = productos.stream().filter(p -> p.getCodigoBarras() != null)
                .collect(Collectors.toMap(ProductoEntity::getCodigoBarras, Function.identity(), (a, b) -> a));
        Map<String, ProductoEntity> porNombre = productos.stream()
                .collect(Collectors.toMap(p -> clave(p.getNombre()), Function.identity(), (a, b) -> a));
        Map<String, ProveedoresEntity> proveedores = proveedoresRepository.findAll().stream()
                .collect(Collectors.toMap(p -> clave(p.getNombre()), Function.identity(), (a, b) -> a));
        ProveedoresEntity porDefecto = pedido.getIdProveedorPorDefecto() == null ? null
                : proveedoresRepository.findById(pedido.getIdProveedorPorDefecto())
                .orElseThrow(() -> new BusinessException("No existe el proveedor " + pedido.getIdProveedorPorDefecto()));

        Map<String, Integer> vistos = new HashMap<>();
        List<Plan> planes = new ArrayList<>();
        for (ImportacionProductosDto.Fila fila : pedido.getFilas()) {
            Plan plan = new Plan(fila.getNumero());
            planes.add(plan);

            String codigo = texto(fila.getCodigoBarras());
            String nombre = texto(fila.getNombre());
            if (codigo == null && nombre == null) {
                plan.errores.add("Falta el código de barras o el nombre");
                continue;
            }
            String claveFila = codigo != null ? "c:" + codigo : "n:" + clave(nombre);
            Integer anterior = vistos.putIfAbsent(claveFila, fila.getNumero());
            if (anterior != null) {
                plan.errores.add("Repite el producto de la fila " + anterior);
            }

            // buscar el producto: primero por código, después por nombre
            ProductoEntity existente = codigo != null ? porCodigo.get(codigo) : null;
            if (existente == null && nombre != null) {
                ProductoEntity mismoNombre = porNombre.get(clave(nombre));
                if (mismoNombre != null && (codigo == null || mismoNombre.getCodigoBarras() == null)) {
                    existente = mismoNombre;
                } else if (mismoNombre != null) {
                    plan.errores.add("Ya existe \"" + mismoNombre.getNombre() + "\" con otro código (" + mismoNombre.getCodigoBarras() + ")");
                }
            }
            plan.existente = existente;
            plan.codigo = codigo;
            plan.nombre = nombre;
            plan.categoria = texto(fila.getCategoria());
            plan.precio = numero(fila.getPrecio(), "precio", plan);
            plan.costo = numero(fila.getCosto(), "costo", plan);
            plan.stockActual = numero(fila.getStockActual(), "stock", plan);
            plan.stockMinimo = numero(fila.getStockMinimo(), "stock mínimo", plan);

            String nombreProveedor = texto(fila.getProveedor());
            if (nombreProveedor != null) {
                plan.proveedor = proveedores.get(clave(nombreProveedor));
                if (plan.proveedor == null) {
                    plan.errores.add("No existe el proveedor \"" + nombreProveedor + "\"");
                }
            } else if (existente == null) {
                plan.proveedor = porDefecto;
            }
            if (plan.proveedor != null && !plan.proveedor.getActivo()
                    && (existente == null || !existente.getProveedor().getId().equals(plan.proveedor.getId()))) {
                plan.errores.add("El proveedor " + plan.proveedor.getNombre() + " está inactivo");
            }

            if (existente == null) {
                if (nombre == null) plan.errores.add("Falta el nombre (es un producto nuevo)");
                if (plan.categoria == null) plan.errores.add("Falta la categoría (es un producto nuevo)");
                if (plan.precio == null && !plan.tieneErrorEn("precio")) plan.errores.add("Falta el precio (es un producto nuevo)");
                if (plan.proveedor == null && nombreProveedor == null) plan.errores.add("Falta el proveedor (elegí uno por defecto o agregá la columna)");
            }
        }
        return planes;
    }

    private static BigDecimal numero(String texto, String campo, Plan plan) {
        try {
            BigDecimal valor = NumeroDePlanilla.leer(texto);
            if (valor != null && valor.signum() < 0) {
                plan.errores.add("El " + campo + " no puede ser negativo");
                return null;
            }
            if (valor != null && valor.compareTo(new BigDecimal("99999999")) > 0) {
                plan.errores.add("El " + campo + " es demasiado grande");
                return null;
            }
            return valor;
        } catch (IllegalArgumentException e) {
            plan.errores.add("El " + campo + ": " + e.getMessage());
            return null;
        }
    }

    private static ProductoEntity nuevoProducto() {
        ProductoEntity p = new ProductoEntity();
        p.setActivo(true);
        p.setStockActual(BigDecimal.ZERO.setScale(2));
        p.setStockMinimo(BigDecimal.ZERO.setScale(2));
        return p;
    }

    private static ResultadoImportacionDto resultado(List<Plan> planes, boolean aplicado) {
        List<FilaResultado> filas = planes.stream().map(Plan::resultado).toList();
        int altas = (int) filas.stream().filter(f -> f.accion() == Accion.ALTA).count();
        int actualizaciones = (int) filas.stream().filter(f -> f.accion() == Accion.ACTUALIZACION).count();
        return new ResultadoImportacionDto(altas, actualizaciones, filas.size() - altas - actualizaciones, aplicado, filas);
    }

    private static String texto(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String clave(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    /** Lo que se va a hacer con una fila. */
    private static final class Plan {
        final int numero;
        final List<String> errores = new ArrayList<>();
        ProductoEntity existente;
        Long productoId;
        String codigo;
        String nombre;
        String categoria;
        BigDecimal precio;
        BigDecimal costo;
        BigDecimal stockActual;
        BigDecimal stockMinimo;
        ProveedoresEntity proveedor;

        Plan(int numero) {
            this.numero = numero;
        }

        boolean tieneErrorEn(String campo) {
            return errores.stream().anyMatch(e -> e.startsWith("El " + campo));
        }

        void aplicarA(ProductoEntity p) {
            boolean nuevo = existente == null;
            if (codigo != null) p.setCodigoBarras(codigo);
            if (nombre != null) p.setNombre(nombre);
            if (categoria != null) p.setCategoria(categoria);
            if (precio != null) p.setPrecio(precio);
            if (costo != null) p.setCosto(costo);
            if (stockMinimo != null) p.setStockMinimo(stockMinimo);
            if (nuevo && stockActual != null) p.setStockActual(stockActual);
            if (proveedor != null) p.setProveedor(proveedor);
        }

        FilaResultado resultado() {
            Accion accion = !errores.isEmpty() ? Accion.ERROR : existente == null ? Accion.ALTA : Accion.ACTUALIZACION;
            Long id = productoId != null ? productoId : existente != null ? existente.getId() : null;
            String nombreMostrado = nombre != null ? nombre : existente != null ? existente.getNombre() : codigo;
            return new FilaResultado(numero, accion, id, nombreMostrado, List.copyOf(errores));
        }
    }
}
