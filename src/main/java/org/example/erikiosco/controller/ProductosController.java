package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ActualizacionPreciosDto;
import org.example.erikiosco.DTO.AplicarPreciosDto;
import org.example.erikiosco.DTO.PrecioNuevoDto;
import org.example.erikiosco.DTO.ImportacionProductosDto;
import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.DTO.ResultadoImportacionDto;
import org.example.erikiosco.services.ImportacionProductosService;
import org.example.erikiosco.services.ActualizacionPreciosService;
import org.example.erikiosco.services.ProductosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/productos")
@RequiredArgsConstructor
public class ProductosController {

    private final ProductosService productosService;
    private final ActualizacionPreciosService actualizacionPreciosService;
    private final ImportacionProductosService importacionProductosService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductosDto crear(@Valid @RequestBody ProductosDto productoDto) {
        return productosService.create(productoDto);
    }

    /** Ej: /productos?buscar=coca&soloActivos=true */
    @GetMapping
    public List<ProductosDto> listar(@RequestParam(required = false) String buscar,
                                     @RequestParam(defaultValue = "false") boolean soloActivos) {
        return productosService.buscar(buscar, soloActivos);
    }

    /** Para el lector de código de barras. */
    @GetMapping("/codigo/{codigo}")
    public ProductosDto porCodigo(@PathVariable String codigo) {
        return productosService.findByCodigoBarras(codigo);
    }

    @GetMapping("/stock-bajo")
    public List<ProductosDto> stockBajo() {
        return productosService.findConStockBajo();
    }

    @GetMapping("/{id}")
    public ProductosDto obtener(@PathVariable Long id) {
        return productosService.findById(id);
    }

    @PutMapping("/{id}")
    public ProductosDto actualizar(@PathVariable Long id, @Valid @RequestBody ProductosDto productoDto) {
        return productosService.update(id, productoDto);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        productosService.activar(id);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        productosService.desactivar(id);
    }

    /** Aumento (o rebaja) de precios en bloque: primero se pide la vista previa, no guarda nada. */
    @PostMapping("/precios/vista-previa")
    public List<PrecioNuevoDto> vistaPreviaDePrecios(@Valid @RequestBody ActualizacionPreciosDto pedido) {
        return actualizacionPreciosService.vistaPrevia(pedido);
    }

    /** Aplica el aumento a los productos elegidos en la vista previa. */
    @PostMapping("/precios/aplicar")
    public List<PrecioNuevoDto> aplicarPrecios(@Valid @RequestBody AplicarPreciosDto pedido) {
        return actualizacionPreciosService.aplicar(pedido);
    }

    /** Importación desde planilla: dice qué pasaría con cada fila, sin guardar. */
    @PostMapping("/importacion/vista-previa")
    public ResultadoImportacionDto vistaPreviaDeImportacion(@Valid @RequestBody ImportacionProductosDto pedido) {
        return importacionProductosService.vistaPrevia(pedido);
    }

    /** Importa la planilla (todo o nada). */
    @PostMapping("/importacion/aplicar")
    public ResultadoImportacionDto importar(@Valid @RequestBody ImportacionProductosDto pedido) {
        return importacionProductosService.aplicar(pedido);
    }
}
