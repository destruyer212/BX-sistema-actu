package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface MarcaRepository extends JpaRepository<Marca, Long>, JpaSpecificationExecutor<Marca> {
    Optional<Marca> findByNombreIgnoreCase(String nombre);
}
