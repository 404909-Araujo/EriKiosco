package org.example.erikiosco.DTO;

import java.math.BigDecimal;

/** Uso interno de los reportes: lo vendido en renglones con costo conocido y cuánto costó. */
public record ResumenCostoDto(BigDecimal ventasConCosto, BigDecimal costo) {
}
