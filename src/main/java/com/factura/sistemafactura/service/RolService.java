package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.PermisoResponse;
import com.factura.sistemafactura.dto.RolResponse;

import java.util.List;

public interface RolService {

    List<RolResponse> listarRoles();

    List<PermisoResponse> listarPermisos();

    RolResponse actualizarPermisos(Long rolId, List<Long> permisoIds);
}
