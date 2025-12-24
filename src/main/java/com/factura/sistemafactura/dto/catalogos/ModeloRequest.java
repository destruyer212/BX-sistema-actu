package com.factura.sistemafactura.dto.catalogos;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class ModeloRequest {

    @NotBlank
    private String nombre;

    private String detalle;

    @NotNull
    private Long marcaId;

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

    public Long getMarcaId() {
        return marcaId;
    }

    public void setMarcaId(Long marcaId) {
        this.marcaId = marcaId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

}
