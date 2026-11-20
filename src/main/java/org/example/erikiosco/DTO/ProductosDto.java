package org.example.erikiosco.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductosDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 60)
    private String nombre;

    @NotBlank
    @Size(max = 60)
    private String categoria;

    // opcional; si se carga no puede repetirse
    @Size(max = 50)
    private String codigoBarras;

    @NotNull
    @PositiveOrZero
    private BigDecimal precio;

    /** Opcional: lo que cuesta reponerlo. Cada compra lo actualiza con el precio pagado. */
    @PositiveOrZero
    private BigDecimal costo;

    @NotNull
    @PositiveOrZero
    private BigDecimal stockActual;

    @NotNull
    @PositiveOrZero
    private BigDecimal stockMinimo;

    // se cambia con /activar y /desactivar
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean activo;

    @NotNull
    private Long idProveedor;
}
