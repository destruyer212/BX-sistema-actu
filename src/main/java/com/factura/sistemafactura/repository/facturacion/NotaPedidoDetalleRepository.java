package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaPedidoDetalleRepository extends JpaRepository<NotaPedidoDetalle, Long> {
    boolean existsByProductoId(Long productoId);
}
