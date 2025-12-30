package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperacionCompraRepository extends JpaRepository<OperacionCompra, Long> {
}
