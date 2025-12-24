package com.factura.sistemafactura.repository.seguridad;

import com.factura.sistemafactura.entity.seguridad.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {
}
