package com.factura.sistemafactura.dto.facturacion.comprobante;

import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.fasterxml.jackson.annotation.JsonFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

public class NotaPedidoFacturarRequest {
    @NotNull
    private TipoComprobanteVenta tipo;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaEmision;
    @NotNull
    private FormaPagoComprobante formaPago;
    @NotNull
    private TipoPagoComprobante tipoPago;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaVencimiento;
    private Integer cuotas;
    private Integer frecuenciaDias;
    private String observaciones;

    public TipoComprobanteVenta getTipo() {
        return tipo;
    }

    public void setTipo(TipoComprobanteVenta tipo) {
        this.tipo = tipo;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDate fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public FormaPagoComprobante getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(FormaPagoComprobante formaPago) {
        this.formaPago = formaPago;
    }

    public TipoPagoComprobante getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(TipoPagoComprobante tipoPago) {
        this.tipoPago = tipoPago;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public Integer getCuotas() {
        return cuotas;
    }

    public void setCuotas(Integer cuotas) {
        this.cuotas = cuotas;
    }

    public Integer getFrecuenciaDias() {
        return frecuenciaDias;
    }

    public void setFrecuenciaDias(Integer frecuenciaDias) {
        this.frecuenciaDias = frecuenciaDias;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
