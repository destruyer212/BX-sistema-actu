package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobanteVenta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long> {
    boolean existsByNotaPedidoId(Long notaPedidoId);
    Optional<ComprobanteVenta> findFirstByNotaPedidoId(Long notaPedidoId);
}
