package com.factura.sistemafactura.event;

public class ComprobanteSunatEvent {

    private final Long comprobanteId;
    private final String accion;

    public ComprobanteSunatEvent(Long comprobanteId, String accion) {
        this.comprobanteId = comprobanteId;
        this.accion = accion;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public String getAccion() {
        return accion;
    }
}
