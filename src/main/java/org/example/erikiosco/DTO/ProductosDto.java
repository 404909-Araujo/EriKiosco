package org.example.erikiosco.DTO;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

    /** Opcional: cuántas unidades trae una caja cerrada (mínimo 2). Null = no se vende por caja. */
    @Positive
    private Integer unidadesPorCaja;

    /** Precio de la caja completa. Obligatorio si se configura la venta por caja. */
    @PositiveOrZero
    private BigDecimal precioCaja;

    /** Código de barras propio de la caja (opcional); no puede repetirse. */
    @Size(max = 50)
    private String codigoBarrasCaja;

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

    /** La caja se configura completa: tamaño, precio y código opcional; si no, no se usa. */
    @JsonIgnore
    @AssertTrue(message = "Para vender por caja indicá al menos 2 unidades y el precio de la caja")
    public boolean isCajaCoherente() {
        if (unidadesPorCaja == null) {
            return precioCaja == null && (codigoBarrasCaja == null || codigoBarrasCaja.isBlank());
        }
        return unidadesPorCaja >= 2 && precioCaja != null && precioCaja.signum() > 0;
    }
}
