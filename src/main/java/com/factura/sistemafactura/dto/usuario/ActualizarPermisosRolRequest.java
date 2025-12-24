package com.factura.sistemafactura.dto.usuario;

import javax.validation.constraints.NotNull;
import java.util.List;

public class ActualizarPermisosRolRequest {

    @NotNull
    private List<Long> permisoIds;

    public List<Long> getPermisoIds() {
        return permisoIds;
    }

    public void setPermisoIds(List<Long> permisoIds) {
        this.permisoIds = permisoIds;
    }
}
