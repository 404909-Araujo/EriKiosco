package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Datos para crear o editar una promoción. */
@Data
public class PromocionRequestDto {

    @NotBlank
    @Size(max = 60)
    private String nombre;

    /** Precio de una promoción completa. */
    @NotNull
    @Positive
    private BigDecimal precio;

    /** Opcionales: si se cargan, la promoción solo se puede vender entre esas fechas (inclusive). */
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;

    /** Si es true, deja de ofrecerse cuando no queda stock para armarla. */
    private Boolean cortaAlAgotarStock;

    @NotEmpty(message = "La promoción debe tener al menos un producto")
    @Valid
    private List<ProductoDePromocion> items;

    @Data
    public static class ProductoDePromocion {
        @NotNull
        private Long productoId;

        @NotNull
        @Positive
        private BigDecimal cantidad;
    }
}
