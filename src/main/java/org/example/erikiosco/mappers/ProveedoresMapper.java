package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.stereotype.Component;

@Component
public class ProveedoresMapper {
    public ProveedoresDto toDTO(ProveedoresEntity entity) {
        ProveedoresDto dto = new ProveedoresDto();
        dto.setId(entity.getId());
        dto.setNombre(entity.getNombre());
        dto.setEmail(entity.getEmail());
        dto.setTelefono(entity.getTelefono());
        dto.setDireccion(entity.getDireccion());
        dto.setActivo(entity.getActivo());
        return dto;
    }
    public static ProveedoresEntity toEntity(ProveedoresDto dto) {
        if (dto == null) return null;

        ProveedoresEntity entity = new ProveedoresEntity();
        entity.setId(dto.getId());
        entity.setNombre(dto.getNombre());
        entity.setEmail(dto.getEmail());
        entity.setTelefono(dto.getTelefono());
        entity.setDireccion(dto.getDireccion());
        entity.setActivo(dto.getActivo() != null ? dto.getActivo() : true);
        return entity;
    }
}
