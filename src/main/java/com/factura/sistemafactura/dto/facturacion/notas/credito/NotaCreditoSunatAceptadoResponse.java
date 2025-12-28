package com.factura.sistemafactura.dto.facturacion.notas.credito;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class NotaCreditoSunatAceptadoResponse {

    private Long id;
    private String tipo;
    private String numero;
    private String receptorNombre;
    private String receptorNumDoc;
    private LocalDateTime fechaRespuestaSunat;
    private LocalDateTime fechaEnvioSunat;
    private BigDecimal total;
    private String sunatEstado;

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

    public LocalDateTime getFechaRespuestaSunat() {
        return fechaRespuestaSunat;
    }

    public void setFechaRespuestaSunat(LocalDateTime fechaRespuestaSunat) {
        this.fechaRespuestaSunat = fechaRespuestaSunat;
    }

    public LocalDateTime getFechaEnvioSunat() {
        return fechaEnvioSunat;
    }

    public void setFechaEnvioSunat(LocalDateTime fechaEnvioSunat) {
        this.fechaEnvioSunat = fechaEnvioSunat;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(String sunatEstado) {
        this.sunatEstado = sunatEstado;
    }
}
