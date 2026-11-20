package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Efectivo que entra o sale de una caja sin ser una venta. No se borra: se anula. */
@Getter
@Setter
@Entity
@Table(name = "MovimientosCaja")
public class MovimientoCajaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_caja", nullable = false)
    private CajaEntity caja;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoMovimiento tipo;

    @Column(name = "monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(name = "motivo", nullable = false, length = 120)
    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    /** Lo que suma (ingreso) o resta (egreso) al efectivo de la caja. */
    public BigDecimal importeConSigno() {
        return tipo == TipoMovimiento.INGRESO ? monto : monto.negate();
    }
}
