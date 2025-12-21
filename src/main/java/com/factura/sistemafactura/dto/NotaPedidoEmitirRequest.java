package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.TipoComprobanteVenta;

import javax.validation.constraints.NotNull;

public class NotaPedidoEmitirRequest {
    @NotNull
    private TipoComprobanteVenta tipo;

    public TipoComprobanteVenta getTipo() {
        return tipo;
    }

    public void setTipo(TipoComprobanteVenta tipo) {
        this.tipo = tipo;
    }
}
