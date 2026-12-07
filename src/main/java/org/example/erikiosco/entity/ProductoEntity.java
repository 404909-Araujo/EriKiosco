package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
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

    @Column(name="codigo_barras", length = 50)
    private String codigoBarras;

    @Column(name="precio",nullable = false,precision = 10, scale = 2)
    private BigDecimal  precio;

    // costo de reposición (último precio de compra); null = desconocido
    @Column(name="costo", precision = 10, scale = 2)
    private BigDecimal costo;

    // venta por caja: cuántas unidades trae la caja y a qué precio se vende completa.
    // El stock siempre se guarda en unidades sueltas. Null = no se vende por caja.
    @Column(name="unidades_por_caja")
    private Integer unidadesPorCaja;

    @Column(name="precio_caja", precision = 10, scale = 2)
    private BigDecimal precioCaja;

    @Column(name="codigo_barras_caja", length = 50)
    private String codigoBarrasCaja;

    @Column(name="stock_actual",nullable = false,precision = 10, scale = 2)
    private BigDecimal  stockActual;

    @Column(name="stock_minimo",nullable = false,precision = 10, scale = 2)
    private BigDecimal stockMinimo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_proveedor", nullable=false)
    private ProveedoresEntity proveedor;

    @Column(name="activo",nullable = false)
    private Boolean activo = true;
}
