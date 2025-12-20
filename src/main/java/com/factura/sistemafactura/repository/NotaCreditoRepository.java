package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.NotaCredito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotaCreditoRepository extends JpaRepository<NotaCredito, Long> {
    Optional<NotaCredito> findFirstByComprobanteVentaId(Long comprobanteVentaId);
}
