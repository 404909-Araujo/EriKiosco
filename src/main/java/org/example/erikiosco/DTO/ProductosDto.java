package org.example.erikiosco.DTO;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductosDto {
    private Long id;
    private String nombre;
    private String categoria;
    private BigDecimal precio;
    private BigDecimal stockActual;
    private BigDecimal stockMinimo;
    private Boolean activo;
    private Long idProveedor;
}
