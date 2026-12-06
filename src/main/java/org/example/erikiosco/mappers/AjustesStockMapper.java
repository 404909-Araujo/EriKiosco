package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.AjusteStockDto;
import org.example.erikiosco.entity.AjusteStockEntity;
import org.springframework.stereotype.Component;

@Component
public class AjustesStockMapper {

    public AjusteStockDto toDTO(AjusteStockEntity entity) {
        return new AjusteStockDto(
                entity.getId(),
                entity.getFecha(),
                entity.getProducto().getId(),
                entity.getProducto().getNombre(),
                entity.getCantidad(),
                entity.getMotivo(),
                entity.getDetalle(),
                entity.getCostoUnitario(),
                entity.getValorTotal(),
                entity.getUsuario().getNombre(),
                Boolean.TRUE.equals(entity.getActivo()));
    }
}
