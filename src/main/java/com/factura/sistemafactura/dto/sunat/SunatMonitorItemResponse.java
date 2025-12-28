package com.factura.sistemafactura.dto.sunat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SunatMonitorItemResponse {

    private Long id;
    private String tipoDocumento;
    private String numero;
    private String receptorNombre;
    private String receptorNumDoc;
    private LocalDateTime fechaEnvio;
    private LocalDateTime fechaRespuesta;
    private String sunatEstado;
    private String sunatMensaje;
    private String sunatTicket;
    private String estadoInterno;
    private BigDecimal total;
    private boolean tieneEvidencia;
    private String bajaEstado;
    private String bajaTicket;
    private String bajaMensaje;
    private LocalDateTime fechaEnvioBaja;
    private LocalDateTime fechaRespuestaBaja;
    private boolean puedeEnviar;
    private boolean puedeDarBaja;
    private boolean puedeConsultarBaja;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getReceptorNombre() {
        return receptorNombre;
    }

    public void setReceptorNombre(String receptorNombre) {
        this.receptorNombre = receptorNombre;
    }

    public String getReceptorNumDoc() {
        return receptorNumDoc;
    }

    public void setReceptorNumDoc(String receptorNumDoc) {
        this.receptorNumDoc = receptorNumDoc;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public LocalDateTime getFechaRespuesta() {
        return fechaRespuesta;
    }

    public void setFechaRespuesta(LocalDateTime fechaRespuesta) {
        this.fechaRespuesta = fechaRespuesta;
    }

    public String getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(String sunatEstado) {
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

    public String getEstadoInterno() {
        return estadoInterno;
    }

    public void setEstadoInterno(String estadoInterno) {
        this.estadoInterno = estadoInterno;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public boolean isTieneEvidencia() {
        return tieneEvidencia;
    }

    public void setTieneEvidencia(boolean tieneEvidencia) {
        this.tieneEvidencia = tieneEvidencia;
    }

    public String getBajaEstado() {
        return bajaEstado;
    }

    public void setBajaEstado(String bajaEstado) {
        this.bajaEstado = bajaEstado;
    }

    public String getBajaTicket() {
        return bajaTicket;
    }

    public void setBajaTicket(String bajaTicket) {
        this.bajaTicket = bajaTicket;
    }

    public String getBajaMensaje() {
        return bajaMensaje;
    }

    public void setBajaMensaje(String bajaMensaje) {
        this.bajaMensaje = bajaMensaje;
    }

    public LocalDateTime getFechaEnvioBaja() {
        return fechaEnvioBaja;
    }

    public void setFechaEnvioBaja(LocalDateTime fechaEnvioBaja) {
        this.fechaEnvioBaja = fechaEnvioBaja;
    }

    public LocalDateTime getFechaRespuestaBaja() {
        return fechaRespuestaBaja;
    }

    public void setFechaRespuestaBaja(LocalDateTime fechaRespuestaBaja) {
        this.fechaRespuestaBaja = fechaRespuestaBaja;
    }

    public boolean isPuedeEnviar() {
        return puedeEnviar;
    }

    public void setPuedeEnviar(boolean puedeEnviar) {
        this.puedeEnviar = puedeEnviar;
    }

    public boolean isPuedeDarBaja() {
        return puedeDarBaja;
    }

    public void setPuedeDarBaja(boolean puedeDarBaja) {
        this.puedeDarBaja = puedeDarBaja;
    }

    public boolean isPuedeConsultarBaja() {
        return puedeConsultarBaja;
    }

    public void setPuedeConsultarBaja(boolean puedeConsultarBaja) {
        this.puedeConsultarBaja = puedeConsultarBaja;
    }
}
