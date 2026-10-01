package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "Ventas")
public class VentasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_venta")
    private Long id;

    @Column(name="fecha", nullable=false)
    private LocalDateTime fecha;

    @Column(name="total", nullable=false)
    private Double total;

    @Column(name="metodo_pago",nullable = false, length = 60)
    private String metodoPago;

    @Column(name="activo", nullable = false)
    private Boolean activo;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;
}
