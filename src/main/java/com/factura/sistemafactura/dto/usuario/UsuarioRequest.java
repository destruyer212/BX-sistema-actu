package com.factura.sistemafactura.dto.usuario;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;

public class UsuarioRequest {

    @NotBlank
    private String usuario;

    @NotBlank
    private String persona;

    @NotBlank
    private String password;

    @NotNull
    private Long rolId;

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

    public Long getRolId() {
        return rolId;
    }

    public void setRolId(Long rolId) {
        this.rolId = rolId;
    }

    public EstadoRegistro getEstado() {
        return estado;
    }

    public void setEstado(EstadoRegistro estado) {
        this.estado = estado;
    }
}
