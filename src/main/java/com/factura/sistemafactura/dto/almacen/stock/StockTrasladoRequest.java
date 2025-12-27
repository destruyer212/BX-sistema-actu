package com.factura.sistemafactura.dto.almacen.stock;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class StockTrasladoRequest {
    @NotNull
    private Long almacenOrigenId;
    @NotNull
    private Long almacenDestinoId;
    @NotNull
    private Long productoId;
    @NotNull
    @Min(1)
    private Integer cantidad;
    private String detalle;

    public Long getAlmacenOrigenId() {
        return almacenOrigenId;
    }

    public void setAlmacenOrigenId(Long almacenOrigenId) {
        this.almacenOrigenId = almacenOrigenId;
    }

    public Long getAlmacenDestinoId() {
        return almacenDestinoId;
    }

    public void setAlmacenDestinoId(Long almacenDestinoId) {
        this.almacenDestinoId = almacenDestinoId;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
