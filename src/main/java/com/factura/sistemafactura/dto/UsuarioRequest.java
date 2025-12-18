package com.factura.sistemafactura.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import com.factura.sistemafactura.entity.EstadoRegistro;

public class UsuarioRequest {

    @NotBlank
    private String usuario;

    @NotBlank
    private String persona;

    @NotBlank
    private String password;

    @NotBlank
    private String rol;

    @NotNull
    private EstadoRegistro estado;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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
}
