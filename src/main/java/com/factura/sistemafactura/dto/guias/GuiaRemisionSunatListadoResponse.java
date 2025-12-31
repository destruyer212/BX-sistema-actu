package com.factura.sistemafactura.dto.guias;

import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;

import java.time.LocalDateTime;

public class GuiaRemisionSunatListadoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private GuiaRemisionEstado estado;
    private SunatEstadoGuia sunatEstado;
    private String sunatMensaje;
    private LocalDateTime sunatFechaEnvio;
    private LocalDateTime sunatFechaRespuesta;
    private String clienteNombre;
    private String clienteDocumento;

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
}
