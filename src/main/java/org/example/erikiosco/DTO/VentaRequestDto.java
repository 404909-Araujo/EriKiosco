package org.example.erikiosco.DTO;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.example.erikiosco.entity.MetodoPago;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos para registrar una venta: productos sueltos, promociones o las dos cosas.
 * El precio y el total NO se reciben: los calcula el servidor con los precios actuales.
 * El usuario sale del token.
 */
@Data
public class VentaRequestDto {

    @NotNull
    private MetodoPago metodoPago;

    @Valid
    private List<ItemVenta> items = new ArrayList<>();

    @Valid
    private List<PromocionVendida> promociones = new ArrayList<>();

    @JsonIgnore
    @AssertTrue(message = "La venta debe tener al menos un producto o una promoción")
    public boolean isConContenido() {
        return (items != null && !items.isEmpty()) || (promociones != null && !promociones.isEmpty());
    }

    @Data
    public static class ItemVenta {
        @NotNull
        private Long productoId;

        /**
         * Cuántas unidades sueltas, o cuántas cajas si {@link #porCaja} es true.
         * Las cajas se venden enteras.
         */
        @NotNull
        @Positive
        private BigDecimal cantidad;

        /** Si se vende la caja cerrada en vez de la unidad suelta. */
        private boolean porCaja;
    }

    @Data
    public static class PromocionVendida {
        @NotNull
        private Long promocionId;

        /** Cuántas promociones completas se llevan. */
        @NotNull
        @Positive
        private Integer cantidad;
    }
}
