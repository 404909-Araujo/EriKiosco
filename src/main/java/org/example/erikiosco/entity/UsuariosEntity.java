package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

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

    @Enumerated(EnumType.STRING)
    @Column(name="rol", nullable=false, length=50)
    private Rol rol;

    // guarda el hash BCrypt, nunca la contraseña en texto plano
    @Column(name="contraseña", nullable=false, length=200)
    private String contrasena;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

    // Código de un solo uso para recuperar la contraseña: se guarda hasheado, con vencimiento
    // y un contador de intentos fallidos. Lo genera un ADMIN y se muestra una sola vez.
    @Column(name="codigo_recuperacion", length=200)
    private String codigoRecuperacion;

    @Column(name="codigo_recuperacion_expira")
    private LocalDateTime codigoRecuperacionExpira;

    @Column(name="codigo_recuperacion_intentos", nullable = false)
    private Integer codigoRecuperacionIntentos = 0;

}
