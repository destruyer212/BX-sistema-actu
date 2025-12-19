package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
    List<Departamento> findByEstadoOrderByNombreAsc(String estado);
}
