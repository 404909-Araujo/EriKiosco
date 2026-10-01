package org.example.erikiosco.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Cantidad de ventas y monto total de un día. */
public record TotalPorDiaDto(LocalDate fecha, Long cantidad, BigDecimal total) {
}
