package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.erikiosco.entity.Rol;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UsuarioRegistroDto {
    @NotBlank
    @Size(max = 60)
    private String nombre;

    @NotNull
    private Rol rol;

    @NotBlank
    @Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres")
    private String contrasena;
}
