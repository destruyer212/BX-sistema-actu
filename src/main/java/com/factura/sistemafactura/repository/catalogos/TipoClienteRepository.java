package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoCliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoClienteRepository extends JpaRepository<TipoCliente, Long> {
    List<TipoCliente> findByEstado(EstadoRegistro estado);
}
