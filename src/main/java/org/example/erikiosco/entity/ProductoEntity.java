package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Entity
@Table(name = "Productos")
public class ProductoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_producto", nullable=false)
    private Long id;

    @Column(name="nombre",nullable = false,length = 60)
    private String nombre;

    @Column(name="categoria",nullable = false,length = 60)
    private String categoria;

    @Column(name="precio",nullable = false,precision = 10, scale = 2)
    private BigDecimal  precio;

    @Column(name="stock_actual",nullable = false,precision = 10, scale = 2)
    private BigDecimal  stockActual;

    @Column(name="stock_minimo",nullable = false,precision = 10, scale = 2)
    private BigDecimal stockMinimo;

    @ManyToOne
    @JoinColumn(name="id_proveedor", nullable=false)
    private ProveedoresEntity proveedor;

    @Column(name="activo",nullable = false)
    private Boolean activo;


    //por las dudas mas adelante quiera ver esos detalles desde los productos
    @OneToMany(mappedBy="producto")
    private List<DetalleVentasEntity> ventasDetalle;

    @OneToMany(mappedBy="producto")
    private List<DetalleComprasEntity> comprasDetalle;

}
