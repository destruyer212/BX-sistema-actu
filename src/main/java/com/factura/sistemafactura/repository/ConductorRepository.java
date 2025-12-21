package com.factura.sistemafactura.repository;

import com.factura.sistemafactura.entity.Conductor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConductorRepository extends JpaRepository<Conductor, Long> {
    Optional<Conductor> findFirstByTipoDocumentoIdAndNumeroDocumento(Long tipoDocumentoId, String numeroDocumento);
    Optional<Conductor> findFirstByNumeroLicencia(String numeroLicencia);
    Optional<Conductor> findFirstByRuc(String ruc);
}
