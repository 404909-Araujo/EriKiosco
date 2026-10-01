package org.example.erikiosco.DTO;

import lombok.Data;

@Data
public class UsuariosDto {
    private Long id;
    private String nombre;
    private String rol;
    private Boolean activo;
}

