package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.MovimientoCompraComprobante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MovimientoCompraComprobanteRepository extends JpaRepository<MovimientoCompraComprobante, Long> {
    List<MovimientoCompraComprobante> findByMovimientoStockId(Long movimientoStockId);
    List<MovimientoCompraComprobante> findByMovimientoStockIdIn(Collection<Long> movimientoStockIds);
}
