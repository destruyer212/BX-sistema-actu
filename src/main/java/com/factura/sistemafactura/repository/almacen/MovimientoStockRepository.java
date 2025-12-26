package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long>, JpaSpecificationExecutor<MovimientoStock> {
    List<MovimientoStock> findByProductoIdAndAlmacenIdOrderByFechaMovimientoDescIdDesc(Long productoId, Long almacenId);
    List<MovimientoStock> findByComprobanteVentaId(Long comprobanteVentaId);
    boolean existsByComprobanteVentaIdAndTipoMovimientoId(Long comprobanteVentaId, Long tipoMovimientoId);
    boolean existsByComprobanteVentaIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(Long comprobanteVentaId,
            Long tipoMovimientoId, Long productoId, Long almacenId);
    boolean existsByNotaCreditoIdAndTipoMovimientoId(Long notaCreditoId, Long tipoMovimientoId);
    boolean existsByNotaCreditoIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(Long notaCreditoId,
            Long tipoMovimientoId, Long productoId, Long almacenId);

    List<MovimientoStock> findByTipoMovimientoIdAndEstado(Long tipoMovimientoId, EstadoMovimiento estado);

    List<MovimientoStock> findByTipoMovimientoIdAndEstadoOrderByFechaMovimientoDescIdDesc(Long tipoMovimientoId,
            EstadoMovimiento estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ms FROM MovimientoStock ms WHERE ms.tipoMovimiento.id = :tipoMovimientoId AND ms.estado = :estado "
            + "ORDER BY ms.almacen.id ASC, ms.producto.id ASC, ms.id ASC")
    List<MovimientoStock> findByTipoMovimientoIdAndEstadoForUpdate(
            @Param("tipoMovimientoId") Long tipoMovimientoId,
            @Param("estado") EstadoMovimiento estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ms FROM MovimientoStock ms WHERE ms.tipoMovimiento.id = :tipoMovimientoId AND ms.estado = :estado "
            + "AND ms.almacen.id = :almacenId ORDER BY ms.producto.id ASC, ms.id ASC")
    List<MovimientoStock> findByTipoMovimientoIdAndEstadoAndAlmacenIdForUpdate(
            @Param("tipoMovimientoId") Long tipoMovimientoId,
            @Param("estado") EstadoMovimiento estado,
            @Param("almacenId") Long almacenId);

    List<MovimientoStock> findByTipoMovimientoIdAndEstadoAndFechaMovimientoBetween(Long tipoMovimientoId,
            EstadoMovimiento estado, LocalDateTime inicio, LocalDateTime fin);

    List<MovimientoStock> findByTipoMovimientoIdAndEstadoAndProductoIdAndAlmacenIdOrderByFechaMovimientoDescIdDesc(
            Long tipoMovimientoId, EstadoMovimiento estado, Long productoId, Long almacenId);

    @Query("SELECT ms FROM MovimientoStock ms WHERE ms.tipoMovimiento.id = :tipoMovimientoId AND ms.estado = :estado "
            + "AND ms.producto.id IN :productoIds AND ms.almacen.id IN :almacenIds")
    List<MovimientoStock> findByTipoMovimientoIdAndEstadoAndProductoIdInAndAlmacenIdIn(
            @Param("tipoMovimientoId") Long tipoMovimientoId,
            @Param("estado") EstadoMovimiento estado,
            @Param("productoIds") List<Long> productoIds,
            @Param("almacenIds") List<Long> almacenIds);

    @Query("SELECT DISTINCT ms.producto.id FROM MovimientoStock ms "
            + "WHERE ms.tipoMovimiento.id = :tipoMovimientoId AND ms.estado = :estado "
            + "AND ms.almacen.id IN :almacenIds")
    List<Long> findProductoIdsByTipoMovimientoIdAndEstadoAndAlmacenIdIn(
            @Param("tipoMovimientoId") Long tipoMovimientoId,
            @Param("estado") EstadoMovimiento estado,
            @Param("almacenIds") List<Long> almacenIds);

    @Query("SELECT ms FROM MovimientoStock ms WHERE ms.tipoMovimiento.id = :tipoMovimientoId AND ms.estado = :estado "
            + "AND ms.producto.id = :productoId AND ms.almacen.id = :almacenId "
            + "AND ms.fechaMovimiento BETWEEN :inicio AND :fin")
    List<MovimientoStock> findPendientesInventarioDelDia(@Param("tipoMovimientoId") Long tipoMovimientoId,
            @Param("estado") EstadoMovimiento estado,
            @Param("productoId") Long productoId,
            @Param("almacenId") Long almacenId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin);
}
