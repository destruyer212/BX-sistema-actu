package com.factura.sistemafactura.dto.facturacion.notas.base;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ComprobanteNotaResponse {

    private Long id;
    private String tipo;
    private String serie;
    private Integer correlativo;
    private String numero;
    private LocalDateTime fechaEmision;
    private Long comprobanteId;
    private String comprobanteAfectado;
    private LocalDateTime comprobanteFechaEmision;
    private BigDecimal comprobanteTotal;
    private String clienteNombre;
    private String clienteDocumento;
    private String motivo;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private String estado;
    private List<ComprobanteNotaDetalleResponse> detalles;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Integer getCorrelativo() {
        return correlativo;
    }

    public void setCorrelativo(Integer correlativo) {
        this.correlativo = correlativo;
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

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getComprobanteAfectado() {
        return comprobanteAfectado;
    }

    public void setComprobanteAfectado(String comprobanteAfectado) {
        this.comprobanteAfectado = comprobanteAfectado;
    }

    public LocalDateTime getComprobanteFechaEmision() {
        return comprobanteFechaEmision;
    }

    public void setComprobanteFechaEmision(LocalDateTime comprobanteFechaEmision) {
        this.comprobanteFechaEmision = comprobanteFechaEmision;
    }

    public BigDecimal getComprobanteTotal() {
        return comprobanteTotal;
    }

    public void setComprobanteTotal(BigDecimal comprobanteTotal) {
        this.comprobanteTotal = comprobanteTotal;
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

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public List<ComprobanteNotaDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobanteNotaDetalleResponse> detalles) {
        this.detalles = detalles;
    }
}
