package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.ComprobanteVentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComprobanteVentaDetalleRepository extends JpaRepository<ComprobanteVentaDetalle, Long> {
    boolean existsByProductoId(Long productoId);
}
