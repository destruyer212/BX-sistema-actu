package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ComprobanteCuotaItemResponse {

    private Long cuotaId;
    private Integer nroCuota;
    private LocalDate fechaVencimiento;
    private BigDecimal monto;
    private BigDecimal montoPagado;
    private BigDecimal saldo;
    private String estado;
    private LocalDate fechaPago;
    private String referenciaPago;
    private String codigoPagoBanco;
    private String codigoPagoBancoFuente;
    private LocalDateTime codigoPagoBancoFecha;
    private Long letraId;
    private String origenDeuda;

    public Long getCuotaId() {
        return cuotaId;
    }

    public void setCuotaId(Long cuotaId) {
        this.cuotaId = cuotaId;
    }

    public Integer getNroCuota() {
        return nroCuota;
    }

    public void setNroCuota(Integer nroCuota) {
        this.nroCuota = nroCuota;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public BigDecimal getMontoPagado() {
        return montoPagado;
    }

    public void setMontoPagado(BigDecimal montoPagado) {
        this.montoPagado = montoPagado;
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

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getReferenciaPago() {
        return referenciaPago;
    }

    public void setReferenciaPago(String referenciaPago) {
        this.referenciaPago = referenciaPago;
    }

    public String getCodigoPagoBanco() {
        return codigoPagoBanco;
    }

    public void setCodigoPagoBanco(String codigoPagoBanco) {
        this.codigoPagoBanco = codigoPagoBanco;
    }

    public String getCodigoPagoBancoFuente() {
        return codigoPagoBancoFuente;
    }

    public void setCodigoPagoBancoFuente(String codigoPagoBancoFuente) {
        this.codigoPagoBancoFuente = codigoPagoBancoFuente;
    }

    public LocalDateTime getCodigoPagoBancoFecha() {
        return codigoPagoBancoFecha;
    }

    public void setCodigoPagoBancoFecha(LocalDateTime codigoPagoBancoFecha) {
        this.codigoPagoBancoFecha = codigoPagoBancoFecha;
    }

    public Long getLetraId() {
        return letraId;
    }

    public void setLetraId(Long letraId) {
        this.letraId = letraId;
    }

    public String getOrigenDeuda() {
        return origenDeuda;
    }

    public void setOrigenDeuda(String origenDeuda) {
        this.origenDeuda = origenDeuda;
    }
}
