package com.factura.sistemafactura.repository.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoMedioContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoMedioContactoRepository extends JpaRepository<TipoMedioContacto, Long> {
    List<TipoMedioContacto> findByEstado(EstadoRegistro estado);
}
