package org.example.erikiosco.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Una promoción tal como la devuelve la API, con los datos calculados para mostrarla y venderla. */
@Data
public class PromocionDto {
    private Long id;
    private String nombre;
    private BigDecimal precio;
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
    private Boolean activo;

    /** Si es true, deja de ofrecerse cuando no queda stock para armarla. */
    private boolean cortaAlAgotarStock;

    /** Activa y dentro de sus fechas hoy. */
    private boolean vigente;
    /** Lo que costarían sus productos comprados sueltos, a los precios actuales. */
    private BigDecimal precioRegular;
    /** precioRegular - precio (negativo si la promoción quedó más cara que comprar suelto). */
    private BigDecimal ahorro;
    /** Cuántas promociones se pueden vender ahora según el stock (0 si algún producto está inactivo). */
    private int disponibles;

    private List<ProductoEnPromocion> items;

    @Data
    public static class ProductoEnPromocion {
        private Long productoId;
        private String productoNombre;
        private BigDecimal cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal stockActual;
        private Boolean productoActivo;
    }
}
