package com.factura.sistemafactura.dto.inventario.aprobacion;

import java.util.List;

public class InventarioAprobacionResponse {
    private List<InventarioAprobadoItemResponse> aprobados;
    private int totalAprobados;

    public List<InventarioAprobadoItemResponse> getAprobados() {
        return aprobados;
    }

    public void setAprobados(List<InventarioAprobadoItemResponse> aprobados) {
        this.aprobados = aprobados;
    }

    public int getTotalAprobados() {
        return totalAprobados;
    }

    public void setTotalAprobados(int totalAprobados) {
        this.totalAprobados = totalAprobados;
    }
}
