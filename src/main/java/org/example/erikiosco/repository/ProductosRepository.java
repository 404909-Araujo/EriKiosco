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
    Optional<ProductoEntity> findByCodigoBarras(String codigoBarras);
    Optional<ProductoEntity> findByCodigoBarrasCaja(String codigoBarrasCaja);

    // Los cast son necesarios: PostgreSQL no puede deducir el tipo de un parámetro que llega en null.

    /** Filtra por texto en el nombre o la categoría (si viene) y opcionalmente solo activos. */
    @Query("""
            select p from ProductoEntity p
            where (cast(:texto as string) is null or lower(p.nombre) like lower(concat('%', cast(:texto as string), '%'))
                                  or lower(p.categoria) like lower(concat('%', cast(:texto as string), '%')))
              and (:soloActivos = false or p.activo = true)
            order by p.nombre""")
    List<ProductoEntity> buscar(@Param("texto") String texto, @Param("soloActivos") boolean soloActivos);
    List<ProductoEntity> findByProveedor(ProveedoresEntity proveedor);

    /** Productos activos (con su proveedor), filtrando opcionalmente por categoría y proveedor. */
    @Query("""
            select p from ProductoEntity p join fetch p.proveedor pr
            where p.activo = true
              and (cast(:categoria as string) is null or lower(p.categoria) = lower(cast(:categoria as string)))
              and (:todosLosProveedores = true or pr.id = :idProveedor)
            order by p.categoria, p.nombre""")
    List<ProductoEntity> activosParaActualizarPrecio(@Param("categoria") String categoria,
                                                     @Param("todosLosProveedores") boolean todosLosProveedores,
                                                     @Param("idProveedor") long idProveedor);

    /** Sin proveedor (null) trae los de todos. */
    default List<ProductoEntity> activosParaActualizarPrecio(String categoria, Long idProveedor) {
        return activosParaActualizarPrecio(categoria, idProveedor == null, idProveedor == null ? 0L : idProveedor);
    }

    @Query("select p from ProductoEntity p where p.activo = true and p.stockActual <= p.stockMinimo order by p.nombre")
    List<ProductoEntity> findConStockBajo();

    // bloquea la fila hasta el fin de la transacción, para que dos ventas simultáneas no pisen el stock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductoEntity p where p.id = :id")
    Optional<ProductoEntity> findByIdParaActualizarStock(@Param("id") Long id);
}
