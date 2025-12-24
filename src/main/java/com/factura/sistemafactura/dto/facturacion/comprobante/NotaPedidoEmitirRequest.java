package com.factura.sistemafactura.dto.facturacion.comprobante;

import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;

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
