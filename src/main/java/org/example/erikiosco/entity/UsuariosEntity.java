package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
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

    // guarda el hash BCrypt (60 caracteres), nunca la contraseña en texto plano
    @Column(name="contraseña", nullable=false, length=60)
    private String contrasena;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

}
