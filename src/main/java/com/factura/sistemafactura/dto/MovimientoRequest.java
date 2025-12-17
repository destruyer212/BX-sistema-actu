package com.factura.sistemafactura.dto;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class MovimientoRequest {
    @NotNull
    private Long productoId;
    @NotNull
    private Long almacenId;
    @NotNull
    private Long tipoMovimientoId;
    @NotNull
    @Min(1)
    private Integer cantidad;
    private String motivo;
    private String detalle;
    private Boolean salida; // true si descuenta stock (para traslados/ajustes negativos)

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Long getTipoMovimientoId() {
        return tipoMovimientoId;
    }

    public void setTipoMovimientoId(Long tipoMovimientoId) {
        this.tipoMovimientoId = tipoMovimientoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Boolean getSalida() {
        return salida;
    }

    public void setSalida(Boolean salida) {
        this.salida = salida;
    }
}
