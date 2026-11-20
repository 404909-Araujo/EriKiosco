package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Confirma una actualización de precios. Lleva los productos elegidos en la vista previa
 * junto con el precio que tenían en ese momento: si alguno cambió mientras tanto (o si se
 * mandó dos veces el mismo pedido) no se aplica nada.
 */
@Data
public class AplicarPreciosDto {
    @NotNull
    @DecimalMin("-90")
    @DecimalMax("500")
    private BigDecimal porcentaje;

    @NotNull
    private Redondeo redondeo;

    @NotEmpty
    private List<@Valid ProductoAActualizar> productos;

    @Data
    public static class ProductoAActualizar {
        @NotNull
        private Long productoId;

        /** Precio que se vio en la vista previa. */
        @NotNull
        private BigDecimal precioActual;
    }
}
