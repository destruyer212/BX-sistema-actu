package com.factura.sistemafactura.dto.catalogos;

import javax.validation.constraints.NotBlank;

public class CategoriaRequest {

    @NotBlank
    private String nombre;

    private String detalle;

    @NotBlank
    private String estado;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
