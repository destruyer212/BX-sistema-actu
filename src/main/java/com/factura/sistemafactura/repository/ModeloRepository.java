package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Modelo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ModeloRepository extends JpaRepository<Modelo, Long>, JpaSpecificationExecutor<Modelo> {
    boolean existsByMarcaIdAndNombreIgnoreCase(Long marcaId, String nombre);
    boolean existsByMarcaIdAndNombreIgnoreCaseAndIdNot(Long marcaId, String nombre, Long id);
}
