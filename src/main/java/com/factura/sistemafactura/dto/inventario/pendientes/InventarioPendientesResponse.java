package com.factura.sistemafactura.dto.inventario.pendientes;

import java.util.List;

public class InventarioPendientesResponse {
    private int totalPendientes;
    private int diasFiltro;
    private List<InventarioPendienteMovimientoResumenResponse> movimientos;

    public int getTotalPendientes() {
        return totalPendientes;
    }

    public void setTotalPendientes(int totalPendientes) {
        this.totalPendientes = totalPendientes;
    }

    public int getDiasFiltro() {
        return diasFiltro;
    }

    public void setDiasFiltro(int diasFiltro) {
        this.diasFiltro = diasFiltro;
    }

    public List<InventarioPendienteMovimientoResumenResponse> getMovimientos() {
        return movimientos;
    }

    public void setMovimientos(List<InventarioPendienteMovimientoResumenResponse> movimientos) {
        this.movimientos = movimientos;
    }
}
