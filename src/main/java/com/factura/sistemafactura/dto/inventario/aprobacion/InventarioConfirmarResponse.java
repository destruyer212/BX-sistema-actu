package com.factura.sistemafactura.dto.inventario.aprobacion;

import java.util.List;

public class InventarioConfirmarResponse {
    private int totalPendientes;
    private int aprobados;
    private int sinCambio;
    private int errores;
    private String mensaje;
    private List<InventarioConfirmarErrorResponse> detalleErrores;

    public int getTotalPendientes() {
        return totalPendientes;
    }

    public void setTotalPendientes(int totalPendientes) {
        this.totalPendientes = totalPendientes;
    }

    public int getAprobados() {
        return aprobados;
    }

    public void setAprobados(int aprobados) {
        this.aprobados = aprobados;
    }

    public int getSinCambio() {
        return sinCambio;
    }

    public void setSinCambio(int sinCambio) {
        this.sinCambio = sinCambio;
    }

    public int getErrores() {
        return errores;
    }

    public void setErrores(int errores) {
        this.errores = errores;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public List<InventarioConfirmarErrorResponse> getDetalleErrores() {
        return detalleErrores;
    }

    public void setDetalleErrores(List<InventarioConfirmarErrorResponse> detalleErrores) {
        this.detalleErrores = detalleErrores;
    }
}
