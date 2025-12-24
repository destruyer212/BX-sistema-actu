package com.factura.sistemafactura.dto.facturacion.pagos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ComprobantePagoResponse {

    private Long pagoId;
    private LocalDateTime fechaPago;
    private BigDecimal montoTotal;
    private String referenciaBanco;
    private String banco;
    private String observacion;
    private Long usuarioId;
    private String usuarioNombre;
    private String evidenciaUrl;
    private String evidenciaNombre;
    private String evidenciaMime;
    private LocalDateTime evidenciaFecha;
    private List<PagoEvidenciaResponse> evidencias;
    private List<ComprobantePagoDetalleResponse> detalle;

    public Long getPagoId() {
        return pagoId;
    }

    public void setPagoId(Long pagoId) {
        this.pagoId = pagoId;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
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

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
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

    public LocalDateTime getEvidenciaFecha() {
        return evidenciaFecha;
    }

    public void setEvidenciaFecha(LocalDateTime evidenciaFecha) {
        this.evidenciaFecha = evidenciaFecha;
    }

    public List<PagoEvidenciaResponse> getEvidencias() {
        return evidencias;
    }

    public void setEvidencias(List<PagoEvidenciaResponse> evidencias) {
        this.evidencias = evidencias;
    }

    public List<ComprobantePagoDetalleResponse> getDetalle() {
        return detalle;
    }

    public void setDetalle(List<ComprobantePagoDetalleResponse> detalle) {
        this.detalle = detalle;
    }
}
