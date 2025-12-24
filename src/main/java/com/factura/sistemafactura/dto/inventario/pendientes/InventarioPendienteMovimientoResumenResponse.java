package com.factura.sistemafactura.dto.inventario.pendientes;

import java.time.LocalDateTime;
import java.util.List;

public class InventarioPendienteMovimientoResumenResponse {
    private Long movimientoStockId;
    private LocalDateTime fechaCreacion;
    private String usuario;
    private String almacen;
    private List<InventarioPendienteDetalleResponse> detalle;

    public Long getMovimientoStockId() {
        return movimientoStockId;
    }

    public void setMovimientoStockId(Long movimientoStockId) {
        this.movimientoStockId = movimientoStockId;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getAlmacen() {
        return almacen;
    }

    public void setAlmacen(String almacen) {
        this.almacen = almacen;
    }

    public List<InventarioPendienteDetalleResponse> getDetalle() {
        return detalle;
    }

    public void setDetalle(List<InventarioPendienteDetalleResponse> detalle) {
        this.detalle = detalle;
    }
}
