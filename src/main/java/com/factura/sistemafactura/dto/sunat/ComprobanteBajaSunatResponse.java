package com.factura.sistemafactura.dto.sunat;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;

import java.time.LocalDateTime;

public class ComprobanteBajaSunatResponse {
    private Long id;
    private String numero;
    private TipoComprobanteVenta tipo;
    private EstadoComprobanteVenta estado;
    private SunatEstado sunatBajaEstado;
    private String sunatBajaTicket;
    private String sunatBajaMensaje;
    private LocalDateTime fechaEnvioBaja;
    private LocalDateTime fechaRespuestaBaja;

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

    public EstadoComprobanteVenta getEstado() {
        return estado;
    }

    public void setEstado(EstadoComprobanteVenta estado) {
        this.estado = estado;
    }

    public SunatEstado getSunatBajaEstado() {
        return sunatBajaEstado;
    }

    public void setSunatBajaEstado(SunatEstado sunatBajaEstado) {
        this.sunatBajaEstado = sunatBajaEstado;
    }

    public String getSunatBajaTicket() {
        return sunatBajaTicket;
    }

    public void setSunatBajaTicket(String sunatBajaTicket) {
        this.sunatBajaTicket = sunatBajaTicket;
    }

    public String getSunatBajaMensaje() {
        return sunatBajaMensaje;
    }

    public void setSunatBajaMensaje(String sunatBajaMensaje) {
        this.sunatBajaMensaje = sunatBajaMensaje;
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
}
