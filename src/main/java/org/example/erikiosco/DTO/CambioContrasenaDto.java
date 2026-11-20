package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Cambio de contraseña. El propio usuario debe mandar la actual;
 * un ADMIN que resetea la de otro usuario solo manda la nueva.
 */
@Data
public class CambioContrasenaDto {
    private String contrasenaActual;

    @NotBlank
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasenaNueva;
}
