package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "DetalleVentas")
public class DetalleVentasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_detalle", nullable=false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_venta", nullable = false)
    private VentasEntity venta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_producto", nullable = false)
    private ProductoEntity producto;

    @Column(name="cantidad", nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidad;

    // copia del precio del producto al momento de la venta
    @Column(name="precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    // costo del producto al momento de la venta (null = desconocido), para calcular la ganancia
    @Column(name="costo_unitario", precision = 10, scale = 2)
    private BigDecimal costoUnitario;

    @Column(name="total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    // si el renglón salió como parte de una promoción (NULL = venta normal)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_promocion")
    private PromocionEntity promocion;
}
