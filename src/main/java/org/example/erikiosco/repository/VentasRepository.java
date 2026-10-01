package org.example.erikiosco.repository;

import org.example.erikiosco.DTO.ProductoVendidoDto;
import org.example.erikiosco.DTO.TotalPorDiaDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.entity.VentasEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VentasRepository extends JpaRepository<VentasEntity, Long> {
    List<VentasEntity> findByActivoTrueOrderByFechaDesc();

    @Query("select v from VentasEntity v where v.activo = true and v.fecha >= :desde and v.fecha < :hasta order by v.fecha")
    List<VentasEntity> findActivasEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    // --- resúmenes (solo ventas activas) ---

    @Query("""
            select new org.example.erikiosco.DTO.TotalPorMetodoDto(v.metodoPago, count(v), sum(v.total))
            from VentasEntity v
            where v.activo = true and v.caja.id = :cajaId
            group by v.metodoPago
            order by v.metodoPago""")
    List<TotalPorMetodoDto> totalesPorMetodoDeCaja(@Param("cajaId") Long cajaId);

    @Query("""
            select new org.example.erikiosco.DTO.TotalPorMetodoDto(v.metodoPago, count(v), sum(v.total))
            from VentasEntity v
            where v.activo = true and v.fecha >= :desde and v.fecha < :hasta
            group by v.metodoPago
            order by v.metodoPago""")
    List<TotalPorMetodoDto> totalesPorMetodoEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
            select new org.example.erikiosco.DTO.TotalPorDiaDto(cast(v.fecha as LocalDate), count(v), sum(v.total))
            from VentasEntity v
            where v.activo = true and v.fecha >= :desde and v.fecha < :hasta
            group by cast(v.fecha as LocalDate)
            order by cast(v.fecha as LocalDate)""")
    List<TotalPorDiaDto> totalesPorDiaEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    /** Ranking por cantidad vendida; el tamaño de la página limita cuántos productos trae. */
    @Query("""
            select new org.example.erikiosco.DTO.ProductoVendidoDto(p.id, p.nombre, sum(d.cantidad), sum(d.total))
            from DetalleVentasEntity d join d.venta v join d.producto p
            where v.activo = true and v.fecha >= :desde and v.fecha < :hasta
            group by p.id, p.nombre
            order by sum(d.cantidad) desc""")
    List<ProductoVendidoDto> masVendidosEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable limite);
}
