package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.UsuarioRolHistorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioRolHistorialRepository extends JpaRepository<UsuarioRolHistorial, Long> {

    List<UsuarioRolHistorial> findByUsuarioIdOrderByFechaCambioDesc(Long usuarioId);
}
