package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "DetalleCompras")
public class DetalleComprasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_detalle_compra", nullable=false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_compra", nullable = false)
    private ComprasEntity compra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_producto", nullable = false)
    private ProductoEntity producto;

    // si se compró por caja, cantidad son cajas; si no, unidades sueltas
    @Column(name="cantidad", nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidad;

    // cuántas unidades traía la caja comprada (null = se compró por unidad)
    @Column(name="unidades_por_caja")
    private Integer unidadesPorCaja;

    // costo que cobró el proveedor por unidad o por caja, según el renglón
    @Column(name="precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;
}
