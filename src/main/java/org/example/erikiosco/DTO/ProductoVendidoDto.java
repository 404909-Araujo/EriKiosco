package org.example.erikiosco.DTO;

import java.math.BigDecimal;

/** Cuánto se vendió de un producto en un período. */
public record ProductoVendidoDto(Long productoId, String nombre, BigDecimal cantidad, BigDecimal total) {
}
