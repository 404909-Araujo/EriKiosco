package org.example.erikiosco.repository;

import jakarta.persistence.LockModeType;
import org.example.erikiosco.entity.ProductoEntity;
import org.example.erikiosco.entity.ProveedoresEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductosRepository extends JpaRepository<ProductoEntity, Long> {
    Optional<ProductoEntity> findByNombre(String nombre);
    List<ProductoEntity> findByProveedor(ProveedoresEntity proveedor);

    @Query("select p from ProductoEntity p where p.activo = true and p.stockActual <= p.stockMinimo order by p.nombre")
    List<ProductoEntity> findConStockBajo();

    // bloquea la fila hasta el fin de la transacción, para que dos ventas simultáneas no pisen el stock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductoEntity p where p.id = :id")
    Optional<ProductoEntity> findByIdParaActualizarStock(@Param("id") Long id);
}
