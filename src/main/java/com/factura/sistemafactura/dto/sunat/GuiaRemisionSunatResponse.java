package com.factura.sistemafactura.dto.sunat;

import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;

import java.time.LocalDateTime;

public class GuiaRemisionSunatResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private SunatEstadoGuia sunatEstado;
    private String sunatMensaje;
    private String sunatTicket;
    private String sunatHash;
    private String sunatCdrNombre;
    private String cdrCodigo;
    private String cdrDescripcion;
    private LocalDateTime fechaEnvioSunat;
    private LocalDateTime fechaRespuestaSunat;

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

    public SunatEstadoGuia getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstadoGuia sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public String getSunatTicket() {
        return sunatTicket;
    }

    public void setSunatTicket(String sunatTicket) {
        this.sunatTicket = sunatTicket;
    }

    public String getSunatHash() {
        return sunatHash;
    }

    public void setSunatHash(String sunatHash) {
        this.sunatHash = sunatHash;
    }

    public String getSunatCdrNombre() {
        return sunatCdrNombre;
    }

    public void setSunatCdrNombre(String sunatCdrNombre) {
        this.sunatCdrNombre = sunatCdrNombre;
    }

    public String getCdrCodigo() {
        return cdrCodigo;
    }

    public void setCdrCodigo(String cdrCodigo) {
        this.cdrCodigo = cdrCodigo;
    }

    public String getCdrDescripcion() {
        return cdrDescripcion;
    }

    public void setCdrDescripcion(String cdrDescripcion) {
        this.cdrDescripcion = cdrDescripcion;
    }

    public LocalDateTime getFechaEnvioSunat() {
        return fechaEnvioSunat;
    }

    public void setFechaEnvioSunat(LocalDateTime fechaEnvioSunat) {
        this.fechaEnvioSunat = fechaEnvioSunat;
    }

    public LocalDateTime getFechaRespuestaSunat() {
        return fechaRespuestaSunat;
    }

    public void setFechaRespuestaSunat(LocalDateTime fechaRespuestaSunat) {
        this.fechaRespuestaSunat = fechaRespuestaSunat;
    }
}
