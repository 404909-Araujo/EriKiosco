package org.example.erikiosco.mappers;

import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.entity.UsuariosEntity;
import org.springframework.stereotype.Component;

@Component
public class UsuariosMapper {
    public UsuariosDto toDTO(UsuariosEntity entity) {
        UsuariosDto dto = new UsuariosDto();
        dto.setId(entity.getId());
        dto.setNombre(entity.getNombre());
        dto.setRol(entity.getRol());
        dto.setActivo(entity.getActivo());
        return dto;
    }
}
