package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComprobanteVentaDetalleRepository extends JpaRepository<ComprobanteVentaDetalle, Long> {
    boolean existsByProductoId(Long productoId);
}
