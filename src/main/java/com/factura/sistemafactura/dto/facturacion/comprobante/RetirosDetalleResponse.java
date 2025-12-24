package com.factura.sistemafactura.dto.facturacion.comprobante;

public class RetirosDetalleResponse {
    private Long almacenId;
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
