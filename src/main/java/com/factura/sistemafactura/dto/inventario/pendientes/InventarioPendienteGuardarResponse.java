package com.factura.sistemafactura.dto.inventario.pendientes;

import java.util.List;

public class InventarioPendienteGuardarResponse {
    private List<InventarioPendienteGuardadoItemResponse> items;
    private int total;
    private int totalSinCambio;
    private int totalErrores;
    private List<InventarioPendienteGuardarErrorResponse> errores;

    public List<InventarioPendienteGuardadoItemResponse> getItems() {
        return items;
    }

    public void setItems(List<InventarioPendienteGuardadoItemResponse> items) {
        this.items = items;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getTotalSinCambio() {
        return totalSinCambio;
    }

    public void setTotalSinCambio(int totalSinCambio) {
        this.totalSinCambio = totalSinCambio;
    }

    public int getTotalErrores() {
        return totalErrores;
    }

    public void setTotalErrores(int totalErrores) {
        this.totalErrores = totalErrores;
    }

    public List<InventarioPendienteGuardarErrorResponse> getErrores() {
        return errores;
    }

    public void setErrores(List<InventarioPendienteGuardarErrorResponse> errores) {
        this.errores = errores;
    }
}
