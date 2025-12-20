package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.NotaPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotaPedidoRepository extends JpaRepository<NotaPedido, Long> {
    Optional<NotaPedido> findTopBySerieOrderByCorrelativoDesc(String serie);
}
