package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobantePago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComprobantePagoRepository extends JpaRepository<ComprobantePago, Long> {

    boolean existsByReferenciaBanco(String referenciaBanco);

    List<ComprobantePago> findByComprobanteIdOrderByFechaPagoDescIdDesc(Long comprobanteId);
}
