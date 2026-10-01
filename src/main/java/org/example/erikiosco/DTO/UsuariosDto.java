package org.example.erikiosco.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.erikiosco.entity.Rol;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UsuariosDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 60)
    private String nombre;

    @NotNull
    private Rol rol;

    // se cambia con /activar y /desactivar
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean activo;
}
