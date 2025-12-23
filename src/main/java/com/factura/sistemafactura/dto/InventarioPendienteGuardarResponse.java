package com.factura.sistemafactura.dto;

import java.util.List;

public class InventarioPendienteGuardarResponse {
    private List<InventarioPendienteGuardadoItemResponse> items;
    private int total;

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
}
