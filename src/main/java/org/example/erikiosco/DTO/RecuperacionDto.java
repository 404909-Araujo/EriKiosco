package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Recuperación de contraseña sin sesión: el usuario manda su nombre, el código de un solo uso
 * que le dio un ADMIN y la contraseña nueva.
 */
@Data
public class RecuperacionDto {
    @NotBlank(message = "Ingresá tu usuario")
    private String nombre;

    @NotBlank(message = "Ingresá el código de recuperación")
    private String codigo;

    @NotBlank
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasenaNueva;
}
