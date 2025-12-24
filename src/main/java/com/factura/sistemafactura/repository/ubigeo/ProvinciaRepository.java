package com.factura.sistemafactura.repository.ubigeo;

import com.factura.sistemafactura.entity.ubigeo.Provincia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProvinciaRepository extends JpaRepository<Provincia, Long> {
    List<Provincia> findByDepartamentoIdAndEstadoOrderByNombreAsc(Long departamentoId, String estado);
}
