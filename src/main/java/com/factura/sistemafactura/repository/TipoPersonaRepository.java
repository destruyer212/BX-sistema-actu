package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoPersona;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoPersonaRepository extends JpaRepository<TipoPersona, Long> {
    List<TipoPersona> findByEstado(EstadoRegistro estado);
}
