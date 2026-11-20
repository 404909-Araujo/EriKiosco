package org.example.erikiosco.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Pedido de vista previa de un aumento (o rebaja) de precios en bloque.
 * Sin filtros toma todos los productos activos.
 */
@Data
public class ActualizacionPreciosDto {
    /** Porcentaje a aplicar: 15 sube un 15 %, -10 baja un 10 %. */
    @NotNull
    @DecimalMin("-90")
    @DecimalMax("500")
    private BigDecimal porcentaje;

    @NotNull
    private Redondeo redondeo;

    /** Opcional: solo los productos de esta categoría. */
    private String categoria;

    /** Opcional: solo los productos de este proveedor. */
    private Long idProveedor;
}
