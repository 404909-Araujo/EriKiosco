package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.VentasDto;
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
        return dto;
    }
}
