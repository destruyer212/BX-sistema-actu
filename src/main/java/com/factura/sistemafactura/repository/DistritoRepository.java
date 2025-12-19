package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Distrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DistritoRepository extends JpaRepository<Distrito, Long> {
    List<Distrito> findByProvinciaIdAndEstadoOrderByNombreAsc(Long provinciaId, String estado);
}
