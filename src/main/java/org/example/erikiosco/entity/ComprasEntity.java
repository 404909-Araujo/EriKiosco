package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "Compras")
public class ComprasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_compra", nullable=false)
    private Long id;

    @Column(name="fecha", nullable=false)
    private LocalDateTime fecha;

    @ManyToOne
    @JoinColumn(name="id_proveedor", nullable=false)
    private ProveedoresEntity proveedor;

    @Column(name="total", nullable=false)
    private Double total;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuariosEntity usuario;
}
