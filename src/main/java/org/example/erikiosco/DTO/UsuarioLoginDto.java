package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UsuarioLoginDto {
    @NotBlank
    private String nombre;

    @NotBlank
    private String contrasena;
}
