package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraResumenResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraResumenResponse;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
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
    List<MovimientoStock> findByDocumentoTipoAndDocumentoIdAndTipoMovimientoIdAndEstado(String documentoTipo,
            Long documentoId, Long tipoMovimientoId, EstadoMovimiento estado);
    boolean existsByDocumentoTipoAndDocumentoIdAndTipoMovimientoId(String documentoTipo, Long documentoId,
            Long tipoMovimientoId);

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

    List<MovimientoStock> findByOperacionCompraIdOrderByFechaMovimientoDescIdDesc(Long operacionCompraId);

    @Query("SELECT new com.factura.sistemafactura.dto.almacen.compra.OperacionCompraResumenResponse(" +
            "oc.id, oc.origen, oc.fechaOperacion, prov.id, prov.nombre, SUM(ms.cantidad), COUNT(ms.id)) " +
            "FROM MovimientoStock ms " +
            "JOIN ms.operacionCompra oc " +
            "LEFT JOIN oc.proveedor prov " +
            "WHERE ms.estado = :estado " +
            "AND ms.direccion = :direccion " +
            "AND ms.tipoMovimiento.id IN :tipoIds " +
            "AND (:desde IS NULL OR oc.fechaOperacion >= :desde) " +
            "AND (:hasta IS NULL OR oc.fechaOperacion <= :hasta) " +
            "GROUP BY oc.id, oc.origen, oc.fechaOperacion, prov.id, prov.nombre " +
            "ORDER BY oc.fechaOperacion DESC, oc.id DESC")
    List<OperacionCompraResumenResponse> fetchResumenOperacionesCompra(
            @Param("estado") EstadoMovimiento estado,
            @Param("direccion") DireccionMovimiento direccion,
            @Param("tipoIds") List<Long> tipoIds,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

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

    @Query("SELECT new com.factura.sistemafactura.dto.almacen.compra.ProductoCompraResumenResponse(" +
            "p.id, p.codigoInventario, p.nombre, SUM(ms.cantidad)) " +
            "FROM MovimientoStock ms " +
            "JOIN ms.producto p " +
            "LEFT JOIN ms.operacionCompra oc " +
            "WHERE ms.estado = :estado " +
            "AND ms.direccion = :direccion " +
            "AND ms.tipoMovimiento.id IN :tipoIds " +
            "AND (:desde IS NULL OR ms.fechaMovimiento >= :desde) " +
            "AND (:hasta IS NULL OR ms.fechaMovimiento <= :hasta) " +
            "AND (:origen IS NULL OR oc.origen = :origen) " +
            "AND (:proveedorId IS NULL OR oc.proveedor.id = :proveedorId) " +
            "GROUP BY p.id, p.codigoInventario, p.nombre " +
            "ORDER BY p.nombre ASC")
    List<ProductoCompraResumenResponse> fetchResumenProductosCompra(
            @Param("estado") EstadoMovimiento estado,
            @Param("direccion") DireccionMovimiento direccion,
            @Param("tipoIds") List<Long> tipoIds,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("origen") OperacionCompraOrigen origen,
            @Param("proveedorId") Long proveedorId);
}
