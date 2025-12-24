package com.factura.sistemafactura.dto.facturacion.pagos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class RegistrarPagoRequest {

    private Long clienteId;
    private Long comprobanteId;
    private LocalDateTime fechaPago;
    private String moneda;
    private BigDecimal montoTotal;
    private String referenciaBanco;
    private String banco;
    private String observacion;
    private List<PagoEvidenciaRequest> evidencias;
    private List<PagoAplicacionRequest> detalle;
    private List<PagoAplicacionRequest> aplicaciones;
    private String evidenciaUrl;
    private String evidenciaNombre;
    private String evidenciaMime;

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }

    public String getReferenciaBanco() {
        return referenciaBanco;
    }

    public void setReferenciaBanco(String referenciaBanco) {
        this.referenciaBanco = referenciaBanco;
    }

    public String getBanco() {
        return banco;
    }

    public void setBanco(String banco) {
        this.banco = banco;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public List<PagoEvidenciaRequest> getEvidencias() {
        return evidencias;
    }

    public void setEvidencias(List<PagoEvidenciaRequest> evidencias) {
        this.evidencias = evidencias;
    }

    public List<PagoAplicacionRequest> getDetalle() {
        return detalle;
    }

    public void setDetalle(List<PagoAplicacionRequest> detalle) {
        this.detalle = detalle;
    }

    public List<PagoAplicacionRequest> getAplicaciones() {
        return aplicaciones;
    }

    public void setAplicaciones(List<PagoAplicacionRequest> aplicaciones) {
        this.aplicaciones = aplicaciones;
    }

    public String getEvidenciaUrl() {
        return evidenciaUrl;
    }

    public void setEvidenciaUrl(String evidenciaUrl) {
        this.evidenciaUrl = evidenciaUrl;
    }

    public String getEvidenciaNombre() {
        return evidenciaNombre;
    }

    public void setEvidenciaNombre(String evidenciaNombre) {
        this.evidenciaNombre = evidenciaNombre;
    }

    public String getEvidenciaMime() {
        return evidenciaMime;
    }

    public void setEvidenciaMime(String evidenciaMime) {
        this.evidenciaMime = evidenciaMime;
    }
}
