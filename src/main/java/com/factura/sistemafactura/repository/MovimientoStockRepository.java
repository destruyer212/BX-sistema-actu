package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long>, JpaSpecificationExecutor<MovimientoStock> {
    List<MovimientoStock> findByProductoIdAndAlmacenIdOrderByFechaMovimientoDescIdDesc(Long productoId, Long almacenId);
    List<MovimientoStock> findByComprobanteVentaId(Long comprobanteVentaId);
    boolean existsByComprobanteVentaIdAndTipoMovimientoId(Long comprobanteVentaId, Long tipoMovimientoId);
}
