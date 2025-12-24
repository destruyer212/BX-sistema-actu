package com.factura.sistemafactura.service.seguridad;

import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import com.factura.sistemafactura.dto.usuario.RolResponse;

import java.util.List;

public interface RolService {

    List<RolResponse> listarRoles();

    List<PermisoResponse> listarPermisos();

    RolResponse actualizarPermisos(Long rolId, List<Long> permisoIds);
}
