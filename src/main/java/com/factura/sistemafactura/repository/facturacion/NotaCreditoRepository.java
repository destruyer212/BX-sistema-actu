package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface NotaCreditoRepository extends JpaRepository<NotaCredito, Long>, JpaSpecificationExecutor<NotaCredito> {
    Optional<NotaCredito> findFirstByComprobanteVentaId(Long comprobanteVentaId);
}
