package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ComprobanteDeudaResponse {

    private Long comprobanteId;
    private String numero;
    private LocalDateTime fechaEmisionReal;
    private BigDecimal total;
    private BigDecimal totalPagado;
    private BigDecimal saldo;
    private String estado;
    private String origenDeuda;
    private String origenLocal;
    private Boolean origenOverride;

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDateTime getFechaEmisionReal() {
        return fechaEmisionReal;
    }

    public void setFechaEmisionReal(LocalDateTime fechaEmisionReal) {
        this.fechaEmisionReal = fechaEmisionReal;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public void setSaldo(BigDecimal saldo) {
        this.saldo = saldo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getOrigenDeuda() {
        return origenDeuda;
    }

    public void setOrigenDeuda(String origenDeuda) {
        this.origenDeuda = origenDeuda;
    }

    public String getOrigenLocal() {
        return origenLocal;
    }

    public void setOrigenLocal(String origenLocal) {
        this.origenLocal = origenLocal;
    }

    public Boolean getOrigenOverride() {
        return origenOverride;
    }

    public void setOrigenOverride(Boolean origenOverride) {
        this.origenOverride = origenOverride;
    }
}
