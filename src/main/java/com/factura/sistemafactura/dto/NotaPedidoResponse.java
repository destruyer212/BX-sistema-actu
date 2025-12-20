package com.factura.sistemafactura.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class NotaPedidoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long clienteId;
    private String estado;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private LocalDateTime fechaCreacion;
    private List<NotaPedidoDetalleResponse> detalles;
    private String ajusteTipo;
    private String ajusteForma;
    private BigDecimal ajusteValor;
    private BigDecimal ajusteMonto;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public List<NotaPedidoDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaPedidoDetalleResponse> detalles) {
        this.detalles = detalles;
    }

    public String getAjusteTipo() {
        return ajusteTipo;
    }

    public void setAjusteTipo(String ajusteTipo) {
        this.ajusteTipo = ajusteTipo;
    }

    public String getAjusteForma() {
        return ajusteForma;
    }

    public void setAjusteForma(String ajusteForma) {
        this.ajusteForma = ajusteForma;
    }

    public BigDecimal getAjusteValor() {
        return ajusteValor;
    }

    public void setAjusteValor(BigDecimal ajusteValor) {
        this.ajusteValor = ajusteValor;
    }

    public BigDecimal getAjusteMonto() {
        return ajusteMonto;
    }

    public void setAjusteMonto(BigDecimal ajusteMonto) {
        this.ajusteMonto = ajusteMonto;
    }
}
