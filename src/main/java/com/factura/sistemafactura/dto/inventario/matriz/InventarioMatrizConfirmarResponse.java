package com.factura.sistemafactura.dto.inventario.matriz;

import java.util.List;

public class InventarioMatrizConfirmarResponse {
    private int totalItems;
    private int aprobados;
    private int sinCambio;
    private int errores;
    private String mensaje;
    private boolean dryRun;
    private List<InventarioMatrizConfirmarErrorResponse> detalleErrores;

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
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

    public boolean isDryRun() {
        return dryRun;
    }

    public void setDryRun(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public List<InventarioMatrizConfirmarErrorResponse> getDetalleErrores() {
        return detalleErrores;
    }

    public void setDetalleErrores(List<InventarioMatrizConfirmarErrorResponse> detalleErrores) {
        this.detalleErrores = detalleErrores;
    }
}
