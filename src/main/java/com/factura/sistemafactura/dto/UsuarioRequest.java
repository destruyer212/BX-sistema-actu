package com.factura.sistemafactura.dto;

import javax.validation.constraints.NotBlank;

public class UsuarioRequest {

    @NotBlank
    private String usuario;

    @NotBlank
    private String persona;

    @NotBlank
    private String password;

    @NotBlank
    private String rol;

    @NotBlank
    private String estado;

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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
