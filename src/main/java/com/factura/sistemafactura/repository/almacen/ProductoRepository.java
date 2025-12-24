package com.factura.sistemafactura.repository.almacen;

import com.factura.sistemafactura.entity.almacen.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {
    Optional<Producto> findByCodigoInventarioIgnoreCase(String codigoInventario);
    Optional<Producto> findByNombreIgnoreCase(String nombre);
}
