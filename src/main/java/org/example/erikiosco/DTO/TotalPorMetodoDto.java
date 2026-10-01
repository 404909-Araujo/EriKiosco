package org.example.erikiosco.DTO;

import org.example.erikiosco.entity.MetodoPago;

import java.math.BigDecimal;

/** Cantidad de ventas y monto total para un método de pago. */
public record TotalPorMetodoDto(MetodoPago metodoPago, Long cantidad, BigDecimal total) {
}
