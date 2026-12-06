package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mercadería que sale del stock sin venderse (consumo propio, rotura, vencimiento).
 * No mueve la caja: el valor se guarda solo como información, al costo del producto.
 */
@Getter
@Setter
@Entity
@Table(name = "AjustesStock", indexes = @Index(name = "ix_ajustes_stock_fecha", columnList = "fecha"))
public class AjusteStockEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ajuste_stock", nullable = false)
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_producto", nullable = false)
    private ProductoEntity producto;

    @Column(name = "cantidad", nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo", nullable = false, length = 20)
    private MotivoAjusteStock motivo;

    @Column(name = "detalle", length = 200)
    private String detalle;

    /** Costo del producto en el momento del ajuste; null si no tenía costo cargado. */
    @Column(name = "costo_unitario", precision = 10, scale = 2)
    private BigDecimal costoUnitario;

    /** costoUnitario × cantidad. Informativo: no es un gasto ni sale de la caja. */
    @Column(name = "valor_total", precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;
}
