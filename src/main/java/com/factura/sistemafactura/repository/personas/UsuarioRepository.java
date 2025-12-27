package com.factura.sistemafactura.repository.personas;

import com.factura.sistemafactura.entity.personas.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsuario(String usuario);
    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);
    boolean existsByUsuarioIgnoreCase(String usuario);

    @EntityGraph(attributePaths = { "rol", "rol.permisos" })
    Optional<Usuario> findOneWithRolAndPermisosByUsuario(String usuario);

    @EntityGraph(attributePaths = { "rol", "rol.permisos" })
    Optional<Usuario> findWithRolAndPermisosById(Long id);
}
