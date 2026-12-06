package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.PromocionDto;
import org.example.erikiosco.DTO.PromocionRequestDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.PromocionEntity;
import org.example.erikiosco.entity.PromocionProductoEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.mappers.PromocionesMapper;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.repository.PromocionesRepository;
import org.example.erikiosco.services.PromocionesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PromocionesServiceImpl implements PromocionesService {

    private final PromocionesRepository promocionesRepository;
    private final ProductosRepository productosRepository;
    private final PromocionesMapper promocionesMapper;

    @Override
    @Transactional(readOnly = true)
    public List<PromocionDto> listar(boolean soloVigentes) {
        return promocionesRepository.findAllByOrderByNombreAsc().stream()
                .map(promocionesMapper::toDTO)
                .filter(dto -> !soloVigentes || (dto.isVigente()
                        && (!dto.isCortaAlAgotarStock() || dto.getDisponibles() > 0)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PromocionDto findById(Long id) {
        return promocionesMapper.toDTO(buscar(id));
    }

    @Override
    @Transactional
    public PromocionDto create(PromocionRequestDto dto) {
        PromocionEntity promo = new PromocionEntity();
        promo.setActivo(true);
        copiarDatos(dto, promo);
        return promocionesMapper.toDTO(promocionesRepository.save(promo));
    }

    @Override
    @Transactional
    public PromocionDto update(Long id, PromocionRequestDto dto) {
        PromocionEntity promo = buscar(id);
        copiarDatos(dto, promo);
        return promocionesMapper.toDTO(promo);
    }

    @Override
    @Transactional
    public void activar(Long id) {
        buscar(id).setActivo(true);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        buscar(id).setActivo(false);
    }

    private void copiarDatos(PromocionRequestDto dto, PromocionEntity promo) {
        String nombre = dto.getNombre().trim();
        promocionesRepository.findByNombreIgnoreCase(nombre)
                .filter(otra -> !otra.getId().equals(promo.getId()))
                .ifPresent(otra -> {
                    throw new BusinessException("Ya existe una promoción llamada " + otra.getNombre());
                });
        if (dto.getFechaDesde() != null && dto.getFechaHasta() != null && dto.getFechaDesde().isAfter(dto.getFechaHasta())) {
            throw new BusinessException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }

        promo.setNombre(nombre);
        promo.setPrecio(dto.getPrecio().setScale(2, RoundingMode.HALF_UP));
        promo.setFechaDesde(dto.getFechaDesde());
        promo.setFechaHasta(dto.getFechaHasta());
        promo.setCortaAlAgotarStock(Boolean.TRUE.equals(dto.getCortaAlAgotarStock()));

        // cantidades pedidas por producto (no se permite repetir un producto)
        Map<Long, BigDecimal> pedidos = new LinkedHashMap<>(); // conserva el orden en que se cargaron
        for (PromocionRequestDto.ProductoDePromocion item : dto.getItems()) {
            if (pedidos.put(item.getProductoId(), item.getCantidad().setScale(2, RoundingMode.HALF_UP)) != null) {
                throw new BusinessException("Hay un producto repetido en la promoción: sumá las cantidades en un solo renglón");
            }
        }

        // se actualizan los renglones existentes en vez de borrar todo y recrear
        promo.getProductos().removeIf(actual -> !pedidos.containsKey(actual.getProducto().getId()));
        for (PromocionProductoEntity actual : promo.getProductos()) {
            actual.setCantidad(pedidos.remove(actual.getProducto().getId()));
        }
        for (Map.Entry<Long, BigDecimal> nuevo : pedidos.entrySet()) {
            ProductoEntity producto = productosRepository.findById(nuevo.getKey())
                    .orElseThrow(() -> new NotFoundException("No existe el producto " + nuevo.getKey()));
            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new BusinessException("El producto " + producto.getNombre() + " está inactivo");
            }
            PromocionProductoEntity item = new PromocionProductoEntity();
            item.setProducto(producto);
            item.setCantidad(nuevo.getValue());
            promo.agregarProducto(item);
        }
    }

    private PromocionEntity buscar(Long id) {
        return promocionesRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la promoción " + id));
    }
}
