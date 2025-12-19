package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoCliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoClienteRepository extends JpaRepository<TipoCliente, Long> {
    List<TipoCliente> findByEstado(EstadoRegistro estado);
}
