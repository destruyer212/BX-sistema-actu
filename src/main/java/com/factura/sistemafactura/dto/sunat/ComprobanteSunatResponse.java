package com.factura.sistemafactura.dto.sunat;

import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;

import java.time.LocalDateTime;

public class ComprobanteSunatResponse {
    private Long id;
    private String numero;
    private TipoComprobanteVenta tipo;
    private SunatEstado sunatEstado;
    private String sunatMensaje;
    private String sunatHash;
    private LocalDateTime fechaEnvioSunat;
    private LocalDateTime fechaRespuestaSunat;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public TipoComprobanteVenta getTipo() {
        return tipo;
    }

    public void setTipo(TipoComprobanteVenta tipo) {
        this.tipo = tipo;
    }

    public SunatEstado getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstado sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public String getSunatHash() {
        return sunatHash;
    }

    public void setSunatHash(String sunatHash) {
        this.sunatHash = sunatHash;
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
