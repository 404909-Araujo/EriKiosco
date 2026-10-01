package org.example.erikiosco.DTO;

import lombok.Data;

/** Respuesta de un login exitoso. Si falla, la API responde 401 con un ErrorResponse. */
@Data
public class UsuarioLoginResponseDto {
    private Long id;
    private String nombre;
    private String rol;
}
