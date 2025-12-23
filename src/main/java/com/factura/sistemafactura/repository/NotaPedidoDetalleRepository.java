package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.NotaPedidoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaPedidoDetalleRepository extends JpaRepository<NotaPedidoDetalle, Long> {
    boolean existsByProductoId(Long productoId);
}
