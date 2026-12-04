package org.example.erikiosco.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Datos para pedir una cuenta de cajero desde la pantalla de entrada. La cuenta queda inactiva:
 * recién puede usarse cuando un ADMIN la activa desde Usuarios.
 */
@Data
public class SolicitudCuentaDto {

    @NotBlank(message = "Ingresá un nombre de usuario")
    @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresá una contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasena;
}
