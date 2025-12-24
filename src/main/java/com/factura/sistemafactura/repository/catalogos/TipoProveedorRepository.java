package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoProveedorRepository extends JpaRepository<TipoProveedor, Long> {
    List<TipoProveedor> findByEstado(EstadoRegistro estado);
}
