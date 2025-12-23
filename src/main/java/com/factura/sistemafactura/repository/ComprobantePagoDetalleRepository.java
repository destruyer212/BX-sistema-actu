package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobantePagoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComprobantePagoDetalleRepository extends JpaRepository<ComprobantePagoDetalle, Long> {

    List<ComprobantePagoDetalle> findByPagoIdOrderByIdAsc(Long pagoId);

    List<ComprobantePagoDetalle> findByPagoIdIn(List<Long> pagoIds);
}
