package org.example.erikiosco.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Combo de productos que se vende a un precio fijo, opcionalmente solo entre dos fechas. */
@Getter
@Setter
@Entity
@Table(name = "Promociones")
public class PromocionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_promocion")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 60)
    private String nombre;

    /** Precio de UNA promoción completa. */
    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "fecha_desde")
    private LocalDate fechaDesde;

    @Column(name = "fecha_hasta")
    private LocalDate fechaHasta;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    /** Si es true, la promoción deja de ofrecerse cuando no alcanza el stock para armarla. */
    @Column(name = "corta_al_agotar_stock", nullable = false)
    private Boolean cortaAlAgotarStock = false;

    @OneToMany(mappedBy = "promocion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PromocionProductoEntity> productos = new ArrayList<>();

    public void agregarProducto(PromocionProductoEntity item) {
        item.setPromocion(this);
        productos.add(item);
    }

    /** Activa y dentro de sus fechas (ambas inclusive). */
    public boolean estaVigente(LocalDate dia) {
        return Boolean.TRUE.equals(activo)
                && (fechaDesde == null || !dia.isBefore(fechaDesde))
                && (fechaHasta == null || !dia.isAfter(fechaHasta));
    }
}
