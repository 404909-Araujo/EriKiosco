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
@Table(name = "Ventas", indexes = @Index(name = "ix_ventas_fecha", columnList = "fecha"))
public class VentasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_venta")
    private Long id;

    @Column(name="fecha", nullable=false)
    private LocalDateTime fecha;

    @Column(name="total", nullable=false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(name="metodo_pago",nullable = false, length = 50)
    private MetodoPago metodoPago;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;

    // caja abierta en el momento de la venta (NULL en ventas anteriores a que existiera la caja)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_caja")
    private CajaEntity caja;

    // los detalles se guardan junto con la venta
    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleVentasEntity> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleVentasEntity detalle) {
        detalle.setVenta(this);
        detalles.add(detalle);
    }
}
