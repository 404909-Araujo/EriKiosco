package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Una acción sensible: quién hizo qué y cuándo. Solo se agregan filas, nunca se modifican. */
@Getter
@Setter
@Entity
@Table(name = "Auditoria")
public class AuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_auditoria")
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    private UsuariosEntity usuario;

    @Column(name = "accion", nullable = false, length = 40)
    private String accion;

    @Column(name = "entidad", nullable = false, length = 30)
    private String entidad;

    @Column(name = "id_entidad")
    private Long idEntidad;

    @Column(name = "detalle", nullable = false, length = 500)
    private String detalle;
}
