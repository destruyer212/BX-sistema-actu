package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Provincia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProvinciaRepository extends JpaRepository<Provincia, Long> {
    List<Provincia> findByDepartamentoIdAndEstadoOrderByNombreAsc(Long departamentoId, String estado);
}
