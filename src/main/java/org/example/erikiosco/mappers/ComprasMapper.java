package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.DTO.DetalleDto;
import org.example.erikiosco.entity.ComprasEntity;
import org.example.erikiosco.entity.DetalleComprasEntity;
import org.springframework.stereotype.Component;

import java.math.RoundingMode;

@Component
public class ComprasMapper {
    public ComprasDto toDTO(ComprasEntity comprasEntity) {
        ComprasDto dto = new ComprasDto();
        dto.setId(comprasEntity.getId());
        dto.setFecha(comprasEntity.getFecha());
        dto.setTotal(comprasEntity.getTotal());
        dto.setProveedorId(comprasEntity.getProveedor().getId());
        dto.setProveedorNombre(comprasEntity.getProveedor().getNombre());
        dto.setUsuarioId(comprasEntity.getUsuario().getId());
        dto.setUsuarioNombre(comprasEntity.getUsuario().getNombre());
        dto.setActivo(comprasEntity.getActivo());
        dto.setFormaPago(comprasEntity.getFormaPago());
        dto.setItems(comprasEntity.getDetalles().stream().map(this::toDTO).toList());
        return dto;
    }

    private DetalleDto toDTO(DetalleComprasEntity detalle) {
        DetalleDto dto = new DetalleDto();
        dto.setProductoId(detalle.getProducto().getId());
        dto.setProductoNombre(detalle.getProducto().getNombre());
        dto.setCantidad(detalle.getCantidad());
        dto.setUnidadesPorCaja(detalle.getUnidadesPorCaja());
        dto.setPrecioUnitario(detalle.getPrecioUnitario());
        dto.setSubtotal(detalle.getPrecioUnitario().multiply(detalle.getCantidad()).setScale(2, RoundingMode.HALF_UP));
        return dto;
    }
}
