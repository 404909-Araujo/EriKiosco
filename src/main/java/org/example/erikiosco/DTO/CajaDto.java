package org.example.erikiosco.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Estado de una caja. Si está abierta, los totales y el efectivo esperado se calculan en el momento;
 * si está cerrada, muestran lo que quedó registrado en el arqueo.
 */
@Data
public class CajaDto {
    private Long id;
    private boolean abierta;

    private LocalDateTime fechaApertura;
    private String usuarioApertura;
    private BigDecimal montoInicial;

    private LocalDateTime fechaCierre;
    private String usuarioCierre;

    private Long cantidadVentas;
    private BigDecimal totalVentas;
    private List<TotalPorMetodoDto> ventasPorMetodo;

    /** Ingresos y egresos de efectivo que no son ventas (los anulados vienen marcados y no suman). */
    private List<MovimientoCajaDto> movimientos;
    private BigDecimal totalIngresos;
    private BigDecimal totalEgresos;

    /** Monto inicial + ventas en efectivo + ingresos - egresos. */
    private BigDecimal efectivoEsperado;
    private BigDecimal efectivoContado;
    /** Contado - esperado: negativo si falta plata, positivo si sobra. */
    private BigDecimal diferencia;
    private String observaciones;
}
