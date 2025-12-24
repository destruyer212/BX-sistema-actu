package com.factura.sistemafactura.dto.usuario;

import com.factura.sistemafactura.entity.seguridad.Permiso;
import com.factura.sistemafactura.entity.seguridad.Rol;

import java.util.Set;
import java.util.stream.Collectors;

public class RolResponse {

    private Long id;
    private String nombre;
    private String descripcion;
    private Set<PermisoResponse> permisos;

    public static RolResponse from(Rol rol) {
        if (rol == null) {
            return null;
        }
        RolResponse dto = new RolResponse();
        dto.setId(rol.getId());
        dto.setNombre(rol.getNombre());
        dto.setDescripcion(rol.getDescripcion());
        Set<Permiso> permisos = rol.getPermisos();
        if (permisos != null) {
            dto.setPermisos(permisos.stream().map(PermisoResponse::from).collect(Collectors.toSet()));
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Set<PermisoResponse> getPermisos() {
        return permisos;
    }

    public void setPermisos(Set<PermisoResponse> permisos) {
        this.permisos = permisos;
    }
}
