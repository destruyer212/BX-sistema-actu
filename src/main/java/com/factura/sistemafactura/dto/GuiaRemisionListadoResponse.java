package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.GuiaRemisionEstado;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class GuiaRemisionListadoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private String numeroDisplay;
    private GuiaRemisionEstado estado;
    private Long clienteId;
    private String clienteNombre;
    private String clienteDocumento;
    private LocalDate fechaInicioTraslado;
    private String motivoTraslado;
    private String modalidadTraslado;
    private Long notaPedidoId;
    private Long comprobanteVentaId;
    private String origenTipo;
    private String origenNumero;
    private String origenDisplay;
    private LocalDateTime creadoEn;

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

    public String getNumeroDisplay() {
        return numeroDisplay;
    }

    public void setNumeroDisplay(String numeroDisplay) {
        this.numeroDisplay = numeroDisplay;
    }

    public GuiaRemisionEstado getEstado() {
        return estado;
    }

    public void setEstado(GuiaRemisionEstado estado) {
        this.estado = estado;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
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

    public LocalDate getFechaInicioTraslado() {
        return fechaInicioTraslado;
    }

    public void setFechaInicioTraslado(LocalDate fechaInicioTraslado) {
        this.fechaInicioTraslado = fechaInicioTraslado;
    }

    public String getMotivoTraslado() {
        return motivoTraslado;
    }

    public void setMotivoTraslado(String motivoTraslado) {
        this.motivoTraslado = motivoTraslado;
    }

    public String getModalidadTraslado() {
        return modalidadTraslado;
    }

    public void setModalidadTraslado(String modalidadTraslado) {
        this.modalidadTraslado = modalidadTraslado;
    }

    public Long getNotaPedidoId() {
        return notaPedidoId;
    }

    public void setNotaPedidoId(Long notaPedidoId) {
        this.notaPedidoId = notaPedidoId;
    }

    public Long getComprobanteVentaId() {
        return comprobanteVentaId;
    }

    public void setComprobanteVentaId(Long comprobanteVentaId) {
        this.comprobanteVentaId = comprobanteVentaId;
    }

    public String getOrigenTipo() {
        return origenTipo;
    }

    public void setOrigenTipo(String origenTipo) {
        this.origenTipo = origenTipo;
    }

    public String getOrigenNumero() {
        return origenNumero;
    }

    public void setOrigenNumero(String origenNumero) {
        this.origenNumero = origenNumero;
    }

    public String getOrigenDisplay() {
        return origenDisplay;
    }

    public void setOrigenDisplay(String origenDisplay) {
        this.origenDisplay = origenDisplay;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}
