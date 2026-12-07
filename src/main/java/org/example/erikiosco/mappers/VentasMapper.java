package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.DetalleDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.entity.DetalleVentasEntity;
import org.example.erikiosco.entity.VentasEntity;
import org.springframework.stereotype.Component;

@Component
public class VentasMapper {
    public VentasDto toDTO(VentasEntity entity) {
        VentasDto dto = new VentasDto();
        dto.setId(entity.getId());
        dto.setFecha(entity.getFecha());
        dto.setTotal(entity.getTotal());
        dto.setMetodoPago(entity.getMetodoPago());
        dto.setActivo(entity.getActivo());
        dto.setUsuarioId(entity.getUsuario().getId());
        dto.setUsuarioNombre(entity.getUsuario().getNombre());
        dto.setCajaId(entity.getCaja() == null ? null : entity.getCaja().getId());
        dto.setItems(entity.getDetalles().stream().map(this::toDTO).toList());
        return dto;
    }

    private DetalleDto toDTO(DetalleVentasEntity detalle) {
        DetalleDto dto = new DetalleDto();
        dto.setProductoId(detalle.getProducto().getId());
        dto.setProductoNombre(detalle.getProducto().getNombre());
        dto.setCantidad(detalle.getCantidad());
        dto.setUnidadesPorCaja(detalle.getUnidadesPorCaja());
        dto.setPrecioUnitario(detalle.getPrecioUnitario());
        dto.setSubtotal(detalle.getTotal());
        if (detalle.getPromocion() != null) {
            dto.setPromocionId(detalle.getPromocion().getId());
            dto.setPromocionNombre(detalle.getPromocion().getNombre());
        }
        return dto;
    }
}
