package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ComprobanteDeudaResumenResponse {

    private Long id;
    private String numero;
    private LocalDateTime fechaEmision;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private BigDecimal saldo;
    private boolean tieneDeudaGenerada;
    private String origenReal;
    private String tipoPago;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public void setIgv(BigDecimal igv) {
        this.igv = igv;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public void setSaldo(BigDecimal saldo) {
        this.saldo = saldo;
    }

    public boolean isTieneDeudaGenerada() {
        return tieneDeudaGenerada;
    }

    public void setTieneDeudaGenerada(boolean tieneDeudaGenerada) {
        this.tieneDeudaGenerada = tieneDeudaGenerada;
    }

    public String getOrigenReal() {
        return origenReal;
    }

    public void setOrigenReal(String origenReal) {
        this.origenReal = origenReal;
    }

    public String getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(String tipoPago) {
        this.tipoPago = tipoPago;
    }
}
