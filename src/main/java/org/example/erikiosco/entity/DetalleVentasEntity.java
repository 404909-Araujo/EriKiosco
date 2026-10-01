package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "DetalleVentas")
public class DetalleVentasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_detalle", nullable=false)
    private Long id;

    @ManyToOne
    @JoinColumn(name="id_venta")
    private VentasEntity venta;

    @ManyToOne
    @JoinColumn(name="id_producto")
    private ProductoEntity producto;

    @Column(name="cantidad")
    private double cantidad;

    @Column(name="precio_unitario")
    private double precioUnitario;

    @Column(name="total")
    private double total;
}
