package com.factura.sistemafactura.dto.almacen.stock;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class AlmacenRequest {

    @NotNull
    @Min(1)
    private Integer numero;

    private String ubicacion;

    public Integer getNumero() {
        return numero;
    }

    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }
}
