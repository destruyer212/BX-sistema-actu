package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.EstadoRegistro;

import java.time.LocalDateTime;

public class UsuarioResponse {

    private Long id;
    private String usuario;
    private String persona;
    private String rol;
    private EstadoRegistro estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
    private LocalDateTime fechaBaja;

    public static UsuarioResponse from(Usuario u) {
        UsuarioResponse dto = new UsuarioResponse();
        dto.setId(u.getId());
        dto.setUsuario(u.getUsuario());
        dto.setPersona(u.getPersona());
        dto.setRol(u.getRol());
        dto.setEstado(u.getEstado());
        dto.setFechaCreacion(u.getFechaCreacion() != null ? u.getFechaCreacion() : u.getUltimoLogin());
        dto.setFechaActualizacion(u.getFechaActualizacion() != null ? u.getFechaActualizacion() : u.getUltimaActividad());
        dto.setFechaBaja(u.getFechaBaja());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getPersona() {
        return persona;
    }

    public void setPersona(String persona) {
        this.persona = persona;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public EstadoRegistro getEstado() {
        return estado;
    }

    public void setEstado(EstadoRegistro estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }
}
