package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    Optional<Proveedor> findByTipoDocumentoIdAndNumeroDocumento(Long tipoDocumentoId, String numeroDocumento);

    Optional<Proveedor> findByTelefono(String telefono);

    Optional<Proveedor> findByCelular(String celular);

    Optional<Proveedor> findByCorreo(String correo);
}
