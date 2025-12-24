package com.factura.sistemafactura.dto.inventario.aprobacion;

import java.time.LocalDate;

public class InventarioAprobacionRequest {
    private LocalDate fecha;

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }
}
