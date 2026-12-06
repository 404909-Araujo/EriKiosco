package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.PromocionDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.PromocionEntity;
import org.example.erikiosco.entity.PromocionProductoEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Component
public class PromocionesMapper {

    public PromocionDto toDTO(PromocionEntity entity) {
        PromocionDto dto = new PromocionDto();
        dto.setId(entity.getId());
        dto.setNombre(entity.getNombre());
        dto.setPrecio(entity.getPrecio());
        dto.setFechaDesde(entity.getFechaDesde());
        dto.setFechaHasta(entity.getFechaHasta());
        dto.setActivo(entity.getActivo());
        dto.setCortaAlAgotarStock(Boolean.TRUE.equals(entity.getCortaAlAgotarStock()));
        dto.setVigente(entity.estaVigente(LocalDate.now()));
        dto.setItems(entity.getProductos().stream().map(this::toDTO).toList());

        BigDecimal regular = BigDecimal.ZERO;
        Integer disponibles = null; // la limita el producto que alcanza para menos promociones
        for (PromocionProductoEntity item : entity.getProductos()) {
            ProductoEntity p = item.getProducto();
            regular = regular.add(p.getPrecio().multiply(item.getCantidad()));
            int alcanza = Boolean.TRUE.equals(p.getActivo())
                    ? p.getStockActual().divide(item.getCantidad(), 0, RoundingMode.DOWN).intValue()
                    : 0;
            disponibles = disponibles == null ? alcanza : Math.min(disponibles, alcanza);
        }
        regular = regular.setScale(2, RoundingMode.HALF_UP);
        dto.setPrecioRegular(regular);
        dto.setAhorro(regular.subtract(entity.getPrecio()));
        dto.setDisponibles(disponibles == null ? 0 : disponibles);
        return dto;
    }

    private PromocionDto.ProductoEnPromocion toDTO(PromocionProductoEntity item) {
        PromocionDto.ProductoEnPromocion dto = new PromocionDto.ProductoEnPromocion();
        dto.setProductoId(item.getProducto().getId());
        dto.setProductoNombre(item.getProducto().getNombre());
        dto.setCantidad(item.getCantidad());
        dto.setPrecioUnitario(item.getProducto().getPrecio());
        dto.setStockActual(item.getProducto().getStockActual());
        dto.setProductoActivo(item.getProducto().getActivo());
        return dto;
    }
}
