package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoMedioContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoMedioContactoRepository extends JpaRepository<TipoMedioContacto, Long> {
    List<TipoMedioContacto> findByEstado(EstadoRegistro estado);
}
