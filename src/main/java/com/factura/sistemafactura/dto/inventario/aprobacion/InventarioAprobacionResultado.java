package com.factura.sistemafactura.dto.inventario.aprobacion;

import java.util.List;

public class InventarioAprobacionResultado {
    private List<InventarioAprobadoItemResponse> aprobados;
    private List<InventarioAprobacionRechazoItemResponse> rechazados;

    public List<InventarioAprobadoItemResponse> getAprobados() {
        return aprobados;
    }

    public void setAprobados(List<InventarioAprobadoItemResponse> aprobados) {
        this.aprobados = aprobados;
    }

    public List<InventarioAprobacionRechazoItemResponse> getRechazados() {
        return rechazados;
    }

    public void setRechazados(List<InventarioAprobacionRechazoItemResponse> rechazados) {
        this.rechazados = rechazados;
    }
}
