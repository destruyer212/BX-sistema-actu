package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoDocumentoRepository extends JpaRepository<TipoDocumento, Long> {
    List<TipoDocumento> findByEstado(EstadoRegistro estado);
}
