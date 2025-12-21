package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.GuiaRemisionEstado;

import java.time.LocalDate;

public class GuiaRemisionListadoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private GuiaRemisionEstado estado;
    private Long clienteId;
    private String clienteNombre;
    private LocalDate fechaInicioTraslado;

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

    public LocalDate getFechaInicioTraslado() {
        return fechaInicioTraslado;
    }

    public void setFechaInicioTraslado(LocalDate fechaInicioTraslado) {
        this.fechaInicioTraslado = fechaInicioTraslado;
    }
}
