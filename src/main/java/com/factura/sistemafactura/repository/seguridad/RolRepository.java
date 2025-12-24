package com.factura.sistemafactura.repository.seguridad;

import com.factura.sistemafactura.entity.seguridad.Rol;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombreIgnoreCase(String nombre);

    @EntityGraph(attributePaths = "permisos")
    List<Rol> findAll(Sort sort);

    @EntityGraph(attributePaths = "permisos")
    Optional<Rol> findWithPermisosById(Long id);
}
