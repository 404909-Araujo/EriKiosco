package org.example.erikiosco.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Gastos de un período: compras a proveedores y otras salidas de plata de la caja.
 * No es una pérdida: la mercadería que queda en stock todavía no se vendió.
 */
public record ReporteGastosDto(
        LocalDate desde,
        LocalDate hasta,
        long cantidadCompras,
        BigDecimal totalCompras,
        BigDecimal comprasConCaja,
        BigDecimal comprasSinCaja,
        List<TotalPorProveedorDto> porProveedor,
        /** Todo el efectivo que salió de las cajas: compras pagadas con caja + otros egresos. */
        BigDecimal totalEgresosCaja,
        /** Egresos cargados a mano (retiros, pagos varios), sin contar los pagos de compras. */
        BigDecimal otrosEgresosCaja,
        /** Compras del período + otros egresos de caja. */
        BigDecimal totalSalidas,
        /** Mercadería retirada sin venta (consumo propio, rotura, vencimiento), al costo. */
        long cantidadAjustesStock,
        /** Valor informativo de esa mercadería. No salió plata de la caja. */
        BigDecimal valorAjustesStock
) {
}
