package com.factura.sistemafactura.dto.guias;

import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;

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
    private String origenTipo;
    private Long origenId;
    private String origenDescripcion;
    private String origenNumero;
    private LocalDateTime creadoEn;
    private SunatEstadoGuia sunatEstado;
    private String sunatTicket;
    private String sunatHash;
    private String sunatCdrNombre;
    private String sunatCdrPath;
    private String sunatXmlPath;
    private String sunatZipPath;
    private String sunatMensaje;
    private LocalDateTime sunatFechaEnvio;
    private LocalDateTime sunatFechaRespuesta;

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

    public String getOrigenTipo() {
        return origenTipo;
    }

    public void setOrigenTipo(String origenTipo) {
        this.origenTipo = origenTipo;
    }

    public Long getOrigenId() {
        return origenId;
    }

    public void setOrigenId(Long origenId) {
        this.origenId = origenId;
    }

    public String getOrigenDescripcion() {
        return origenDescripcion;
    }

    public void setOrigenDescripcion(String origenDescripcion) {
        this.origenDescripcion = origenDescripcion;
    }

    public String getOrigenNumero() {
        return origenNumero;
    }

    public void setOrigenNumero(String origenNumero) {
        this.origenNumero = origenNumero;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public SunatEstadoGuia getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstadoGuia sunatEstado) {
        this.sunatEstado = sunatEstado;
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

    public String getSunatCdrPath() {
        return sunatCdrPath;
    }

    public void setSunatCdrPath(String sunatCdrPath) {
        this.sunatCdrPath = sunatCdrPath;
    }

    public String getSunatXmlPath() {
        return sunatXmlPath;
    }

    public void setSunatXmlPath(String sunatXmlPath) {
        this.sunatXmlPath = sunatXmlPath;
    }

    public String getSunatZipPath() {
        return sunatZipPath;
    }

    public void setSunatZipPath(String sunatZipPath) {
        this.sunatZipPath = sunatZipPath;
    }

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public LocalDateTime getSunatFechaEnvio() {
        return sunatFechaEnvio;
    }

    public void setSunatFechaEnvio(LocalDateTime sunatFechaEnvio) {
        this.sunatFechaEnvio = sunatFechaEnvio;
    }

    public LocalDateTime getSunatFechaRespuesta() {
        return sunatFechaRespuesta;
    }

    public void setSunatFechaRespuesta(LocalDateTime sunatFechaRespuesta) {
        this.sunatFechaRespuesta = sunatFechaRespuesta;
    }
}
