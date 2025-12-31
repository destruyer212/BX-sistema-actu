package com.factura.sistemafactura.dto.dashboard;

import java.time.LocalDateTime;

public class DashboardActividadResponse {

    private LocalDateTime fecha;
    private String tipo;
    private String referencia;
    private String usuarioNombre;
    private String estado;
    private String urlDetalle;

    public DashboardActividadResponse() {
    }

    public DashboardActividadResponse(LocalDateTime fecha,
                                      String tipo,
                                      String referencia,
                                      String usuarioNombre,
                                      String estado,
                                      String urlDetalle) {
        this.fecha = fecha;
        this.tipo = tipo;
        this.referencia = referencia;
        this.usuarioNombre = usuarioNombre;
        this.estado = estado;
        this.urlDetalle = urlDetalle;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getUrlDetalle() {
        return urlDetalle;
    }

    public void setUrlDetalle(String urlDetalle) {
        this.urlDetalle = urlDetalle;
    }
}
