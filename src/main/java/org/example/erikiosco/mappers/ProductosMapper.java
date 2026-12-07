package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.entity.ProductoEntity;
import org.springframework.stereotype.Component;


@Component
public class ProductosMapper {
    public ProductosDto toDTO(ProductoEntity entity) {
        ProductosDto dto = new ProductosDto();
        dto.setId(entity.getId());
        dto.setNombre(entity.getNombre());
        dto.setCategoria(entity.getCategoria());
        dto.setCodigoBarras(entity.getCodigoBarras());
        dto.setPrecio(entity.getPrecio());
        dto.setCosto(entity.getCosto());
        dto.setUnidadesPorCaja(entity.getUnidadesPorCaja());
        dto.setPrecioCaja(entity.getPrecioCaja());
        dto.setCodigoBarrasCaja(entity.getCodigoBarrasCaja());
        dto.setStockActual(entity.getStockActual());
        dto.setStockMinimo(entity.getStockMinimo());
        dto.setActivo(entity.getActivo());
        dto.setIdProveedor(entity.getProveedor().getId());
        return dto;
    }
}
