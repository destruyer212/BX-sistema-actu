package com.factura.sistemafactura.dto.facturacion.notas.credito;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class NotaCreditoPrefillResponse {
    private Long comprobanteId;
    private String comprobanteTipo;
    private String comprobanteSerie;
    private Integer comprobanteCorrelativo;
    private String comprobanteNumero;
    private LocalDateTime fechaEmision;
    private LocalDateTime fechaEmisionReal;
    private String sunatEstado;
    private LocalDateTime fechaRespuestaSunat;
    private String clienteNombre;
    private String clienteDocumento;
    private String clienteDireccion;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private List<NotaCreditoPrefillDetalle> detalles;

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getComprobanteTipo() {
        return comprobanteTipo;
    }

    public void setComprobanteTipo(String comprobanteTipo) {
        this.comprobanteTipo = comprobanteTipo;
    }

    public String getComprobanteSerie() {
        return comprobanteSerie;
    }

    public void setComprobanteSerie(String comprobanteSerie) {
        this.comprobanteSerie = comprobanteSerie;
    }

    public Integer getComprobanteCorrelativo() {
        return comprobanteCorrelativo;
    }

    public void setComprobanteCorrelativo(Integer comprobanteCorrelativo) {
        this.comprobanteCorrelativo = comprobanteCorrelativo;
    }

    public String getComprobanteNumero() {
        return comprobanteNumero;
    }

    public void setComprobanteNumero(String comprobanteNumero) {
        this.comprobanteNumero = comprobanteNumero;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public LocalDateTime getFechaEmisionReal() {
        return fechaEmisionReal;
    }

    public void setFechaEmisionReal(LocalDateTime fechaEmisionReal) {
        this.fechaEmisionReal = fechaEmisionReal;
    }

    public String getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(String sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public LocalDateTime getFechaRespuestaSunat() {
        return fechaRespuestaSunat;
    }

    public void setFechaRespuestaSunat(LocalDateTime fechaRespuestaSunat) {
        this.fechaRespuestaSunat = fechaRespuestaSunat;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    public String getClienteDireccion() {
        return clienteDireccion;
    }

    public void setClienteDireccion(String clienteDireccion) {
        this.clienteDireccion = clienteDireccion;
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

    public List<NotaCreditoPrefillDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaCreditoPrefillDetalle> detalles) {
        this.detalles = detalles;
    }
}
