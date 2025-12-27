package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByTipoDocumentoIdAndNumeroDocumento(Long tipoDocumentoId, String numeroDocumento);
    Optional<Cliente> findByRuc(String ruc);
    Optional<Cliente> findByRepresentanteDni(String representanteDni);
}
