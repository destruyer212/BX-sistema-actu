package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConductorRepository extends JpaRepository<Conductor, Long> {
    List<Conductor> findByEstado(EstadoRegistro estado);
    Optional<Conductor> findFirstByTipoDocumentoIdAndNumeroDocumento(Long tipoDocumentoId, String numeroDocumento);
    Optional<Conductor> findFirstByNumeroLicencia(String numeroLicencia);
    Optional<Conductor> findFirstByRuc(String ruc);
}
