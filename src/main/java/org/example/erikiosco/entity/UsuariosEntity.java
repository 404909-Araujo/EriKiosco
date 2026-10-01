package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Data
@Entity
@Table(name="Usuarios")
public class UsuariosEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_usuario")
    private Long id;

    @Column(name="nombre", nullable=false, length=60)
    private String nombre;

    @Column(name="rol", nullable=false, length=60)
    private String rol;

    @Column(name="contraseña", nullable=false, length=60)
    private String contrasena;

    @Column(name="activo", nullable = false)
    private Boolean activo;

    @OneToMany(mappedBy = "usuario")
    private List<VentasEntity> ventas;

    @OneToMany(mappedBy = "usuario")
    private List<ComprasEntity> compras;

}
