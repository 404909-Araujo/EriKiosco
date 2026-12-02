package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Datos para crear el primer ADMIN cuando la base está vacía y no se usaron las variables
 * {@code ADMIN_NOMBRE}/{@code ADMIN_CONTRASENA}. Es público, pero solo funciona si no hay ningún usuario.
 */
@Data
public class PrimerAdminDto {

    @NotBlank(message = "Ingresá un nombre de usuario")
    @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresá una contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasena;
}
