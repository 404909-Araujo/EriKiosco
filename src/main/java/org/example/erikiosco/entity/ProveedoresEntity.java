package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "Proveedores")
public class ProveedoresEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_proveedor", nullable=false)
    private Long id;

    @Column(name="nombre", nullable=false, length=60)
    private String nombre;

    @Column(name="telefono", length=50)
    private String telefono;

    @Column(name="email", length=50)
    private String email;

    @Column(name="direccion", length=60)
    private String direccion;

    @Column(name="activo", nullable = false)
    private Boolean activo = true;

}
