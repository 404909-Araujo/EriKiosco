package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "Compras", indexes = @Index(name = "ix_compras_fecha", columnList = "fecha"))
public class ComprasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_compra", nullable=false)
    private Long id;

    @Column(name="fecha", nullable=false)
    private LocalDateTime fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_proveedor", nullable=false)
    private ProveedoresEntity proveedor;

    @Column(name="total", nullable=false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pago", nullable = false, length = 20)
    private FormaPagoCompra formaPago = FormaPagoCompra.OTRO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;

    // si se pagó con el efectivo de la caja, el egreso que generó
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_movimiento_caja")
    private MovimientoCajaEntity movimientoCaja;

    // los detalles se guardan junto con la compra
    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleComprasEntity> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleComprasEntity detalle) {
        detalle.setCompra(this);
        detalles.add(detalle);
    }
}
