package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "DetalleCompras")
public class DetalleComprasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_detalle_compra", nullable=false)
    private Long id;

    @ManyToOne
    @JoinColumn(name="id_compra")
    private ComprasEntity compra;

    @ManyToOne
    @JoinColumn(name="id_producto")
    private ProductoEntity producto;

    @Column(name="cantidad")
    private Double cantidad;

    @Column(name="precio_unitario")
    private Double precioUnitario;
}
