package com.factura.sistemafactura.dto.personas.funcionarios;

import javax.validation.constraints.NotBlank;

public class TipoFuncionarioRequest {

    @NotBlank
    private String codigo;

    @NotBlank
    private String nombre;

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
