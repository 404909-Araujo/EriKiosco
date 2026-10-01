package org.example.erikiosco.DTO;

import lombok.Data;

@Data
public class UsuarioLoginResponseDto {
    private Long id;
    private String nombre;
    private String rol;
    private String mensaje;
}
