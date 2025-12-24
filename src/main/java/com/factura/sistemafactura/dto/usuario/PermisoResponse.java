package com.factura.sistemafactura.dto.usuario;

import com.factura.sistemafactura.entity.seguridad.Permiso;

public class PermisoResponse {

    private Long id;
    private String codigo;
    private String descripcion;
    private String modulo;

    public static PermisoResponse from(Permiso permiso) {
        if (permiso == null) {
            return null;
        }
        PermisoResponse dto = new PermisoResponse();
        dto.setId(permiso.getId());
        dto.setCodigo(permiso.getCodigo());
        dto.setDescripcion(permiso.getDescripcion());
        dto.setModulo(permiso.getModulo());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getModulo() {
        return modulo;
    }

    public void setModulo(String modulo) {
        this.modulo = modulo;
    }
}
