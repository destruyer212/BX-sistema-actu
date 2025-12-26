package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface StockAlmacenRepository extends JpaRepository<StockAlmacen, Long> {

    Optional<StockAlmacen> findByProductoIdAndAlmacenId(Long productoId, Long almacenId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sa FROM StockAlmacen sa WHERE sa.producto.id = :productoId AND sa.almacen.id = :almacenId")
    Optional<StockAlmacen> findByProductoIdAndAlmacenIdForUpdate(
            @Param("productoId") Long productoId,
            @Param("almacenId") Long almacenId);

    @Query("SELECT COALESCE(SUM(sa.stock), 0) FROM StockAlmacen sa WHERE sa.almacen.id = :almacenId")
    Integer sumStockByAlmacenId(@Param("almacenId") Long almacenId);

    @Query("SELECT sa.almacen.id, COALESCE(SUM(sa.stock), 0) FROM StockAlmacen sa WHERE sa.almacen.id IN :almacenIds GROUP BY sa.almacen.id")
    List<Object[]> sumStockByAlmacenes(@Param("almacenIds") List<Long> almacenIds);

    List<StockAlmacen> findByProductoId(Long productoId);

    @Query("SELECT sa FROM StockAlmacen sa WHERE sa.producto.id IN :productoIds AND sa.almacen.id IN :almacenIds")
    List<StockAlmacen> findByProductoIdInAndAlmacenIdIn(@Param("productoIds") List<Long> productoIds,
            @Param("almacenIds") List<Long> almacenIds);
}
