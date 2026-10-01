package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.entity.ComprasEntity;
import org.springframework.stereotype.Component;

import java.security.PublicKey;

@Component
public class ComprasMapper {
    public ComprasDto toDTO(ComprasEntity comprasEntity) {
        ComprasDto dto = new ComprasDto();
        dto.setId(comprasEntity.getId());
        dto.setFecha(comprasEntity.getFecha());
        dto.setTotal(comprasEntity.getTotal());
        dto.setProveedorId(comprasEntity.getProveedor().getId());
        dto.setActivo(comprasEntity.getActivo());
        dto.setUsuarioId(comprasEntity.getUsuario().getId());
        return dto;
    }
    public static ComprasEntity toEntity(ComprasDto dto) {
        if (dto == null) {
            return null;
        }
        ComprasEntity entity = new ComprasEntity();
        entity.setId(dto.getId());
        entity.setFecha(dto.getFecha());
        entity.setTotal(dto.getTotal());
        entity.setProveedor(dto.getProveedorId());
        entity.setActivo(dto.getActivo());

    }
}
