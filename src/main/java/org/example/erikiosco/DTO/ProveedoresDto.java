package org.example.erikiosco.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProveedoresDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 60)
    private String nombre;

    @NotBlank
    @Size(max = 50)
    private String telefono;

    @Email
    @Size(max = 50)
    private String email;

    @Size(max = 60)
    private String direccion;

    // se cambia con /activar y /desactivar
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean activo;
}
