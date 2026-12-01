package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Última vía cuando nadie puede entrar: un ADMIN se resetea la contraseña con la clave maestra
 * del servidor (erikiosco.recuperacion.clave / RECUPERACION_CLAVE).
 */
@Data
public class RecuperacionAdminDto {
    @NotBlank(message = "Ingresá el usuario ADMIN")
    private String nombre;

    @NotBlank(message = "Ingresá la clave de recuperación")
    private String clave;

    @NotBlank
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasenaNueva;
}
