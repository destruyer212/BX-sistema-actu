package com.factura.sistemafactura.dto.inventario.pendientes;

import java.time.LocalDateTime;

public class InventarioPendienteMetadataResponse {
    private LocalDateTime fechaServidor;
    private int diasHabilesVentana;
    private int pendientesFueraVentana;

    public LocalDateTime getFechaServidor() {
        return fechaServidor;
    }

    public void setFechaServidor(LocalDateTime fechaServidor) {
        this.fechaServidor = fechaServidor;
    }

    public int getDiasHabilesVentana() {
        return diasHabilesVentana;
    }

    public void setDiasHabilesVentana(int diasHabilesVentana) {
        this.diasHabilesVentana = diasHabilesVentana;
    }

    public int getPendientesFueraVentana() {
        return pendientesFueraVentana;
    }

    public void setPendientesFueraVentana(int pendientesFueraVentana) {
        this.pendientesFueraVentana = pendientesFueraVentana;
    }
}
