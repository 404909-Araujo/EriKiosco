package org.example.erikiosco.DTO;

import lombok.Data;
import org.example.erikiosco.entity.Rol;

import java.time.Instant;

/**
 * Respuesta de un login exitoso. El token se manda en las siguientes peticiones como
 * {@code Authorization: Bearer <token>}. Si el login falla, la API responde 401 con un ErrorResponse.
 */
@Data
public class UsuarioLoginResponseDto {
    private String token;
    private String tipo = "Bearer";
    private Instant expiraEn;
    private Long id;
    private String nombre;
    private Rol rol;
}
