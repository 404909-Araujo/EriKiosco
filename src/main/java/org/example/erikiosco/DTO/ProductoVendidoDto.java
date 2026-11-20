package org.example.erikiosco.DTO;

import java.math.BigDecimal;

/** Cuánto se vendió de un producto en un período y cuánto se ganó (null si nunca tuvo costo cargado). */
public record ProductoVendidoDto(Long productoId, String nombre, BigDecimal cantidad, BigDecimal total, BigDecimal ganancia) {
}
