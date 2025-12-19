package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoProveedorRepository extends JpaRepository<TipoProveedor, Long> {
    List<TipoProveedor> findByEstado(EstadoRegistro estado);
}
