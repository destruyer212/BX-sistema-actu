package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.StockAlmacen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StockAlmacenRepository extends JpaRepository<StockAlmacen, Long> {
    Optional<StockAlmacen> findByProductoIdAndAlmacenId(Long productoId, Long almacenId);
}
