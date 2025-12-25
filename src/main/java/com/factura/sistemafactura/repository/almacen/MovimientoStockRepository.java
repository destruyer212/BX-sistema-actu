package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long>, JpaSpecificationExecutor<MovimientoStock> {
    List<MovimientoStock> findByProductoIdAndAlmacenIdOrderByFechaMovimientoDescIdDesc(Long productoId, Long almacenId);
    List<MovimientoStock> findByComprobanteVentaId(Long comprobanteVentaId);
    boolean existsByComprobanteVentaIdAndTipoMovimientoId(Long comprobanteVentaId, Long tipoMovimientoId);
    boolean existsByNotaCreditoIdAndTipoMovimientoId(Long notaCreditoId, Long tipoMovimientoId);
    boolean existsByNotaCreditoIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(Long notaCreditoId,
            Long tipoMovimientoId, Long productoId, Long almacenId);

    List<MovimientoStock> findByTipoMovimientoIdAndEstado(Long tipoMovimientoId, EstadoMovimiento estado);

    List<MovimientoStock> findByTipoMovimientoIdAndEstadoOrderByFechaMovimientoDescIdDesc(Long tipoMovimientoId,
            EstadoMovimiento estado);

    List<MovimientoStock> findByTipoMovimientoIdAndEstadoAndFechaMovimientoBetween(Long tipoMovimientoId,
            EstadoMovimiento estado, LocalDateTime inicio, LocalDateTime fin);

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
