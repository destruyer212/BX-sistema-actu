package com.factura.sistemafactura.dto.auth;

import javax.validation.constraints.NotBlank;

public class LoginRequest {

    @NotBlank
    private String usuario;

    @NotBlank
    private String contrasena;

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }
}
