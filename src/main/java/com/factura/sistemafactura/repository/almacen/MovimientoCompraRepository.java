package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MovimientoCompraRepository extends JpaRepository<MovimientoCompra, Long> {
    List<MovimientoCompra> findByMovimientoStockIdIn(Collection<Long> movimientoIds);
    java.util.Optional<MovimientoCompra> findFirstByMovimientoStockId(Long movimientoId);
}
