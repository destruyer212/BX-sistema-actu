package com.factura.sistemafactura.dto.usuario;

import javax.validation.constraints.NotNull;

public class AsignarRolRequest {

    @NotNull
    private Long rolId;

    private String motivo;

    public Long getRolId() {
        return rolId;
    }

    public void setRolId(Long rolId) {
        this.rolId = rolId;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
