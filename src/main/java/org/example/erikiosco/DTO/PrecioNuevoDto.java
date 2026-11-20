package org.example.erikiosco.DTO;

import java.math.BigDecimal;

/** Un renglón de la vista previa (o del resultado) de una actualización de precios. */
public record PrecioNuevoDto(
        Long productoId,
        String nombre,
        String categoria,
        String proveedorNombre,
        BigDecimal precioActual,
        BigDecimal precioNuevo) {
}
