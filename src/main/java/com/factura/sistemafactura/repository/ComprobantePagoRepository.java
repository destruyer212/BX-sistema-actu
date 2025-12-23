package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobantePago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComprobantePagoRepository extends JpaRepository<ComprobantePago, Long> {

    boolean existsByReferenciaBanco(String referenciaBanco);

    List<ComprobantePago> findByComprobanteIdOrderByFechaPagoDescIdDesc(Long comprobanteId);
}
