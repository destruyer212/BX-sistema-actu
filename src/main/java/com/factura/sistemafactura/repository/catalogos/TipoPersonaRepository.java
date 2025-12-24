package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoPersonaRepository extends JpaRepository<TipoPersona, Long> {
    List<TipoPersona> findByEstado(EstadoRegistro estado);
}
