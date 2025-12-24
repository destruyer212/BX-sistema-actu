package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobantePagoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComprobantePagoDetalleRepository extends JpaRepository<ComprobantePagoDetalle, Long> {

    List<ComprobantePagoDetalle> findByPagoIdOrderByIdAsc(Long pagoId);

    List<ComprobantePagoDetalle> findByPagoIdIn(List<Long> pagoIds);
}
