package com.factura.sistemafactura.dto.facturacion.comprobante;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class NotaPedidoDetalleRetiroRequest {
    @NotNull
    private Long almacenId;
    @NotNull
    @Min(0)
    private Integer cantidad;

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
