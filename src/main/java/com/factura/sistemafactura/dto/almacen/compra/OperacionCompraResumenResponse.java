package com.factura.sistemafactura.dto.almacen.compra;

import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import java.time.LocalDateTime;

public class OperacionCompraResumenResponse {

    private Long operacionId;
    private OperacionCompraOrigen origen;
    private LocalDateTime fechaOperacion;
    private Long proveedorId;
    private String proveedorNombre;
    private Long cantidadTotal;
    private Long totalMovimientos;
    private String estadoRegularizacion;

    public OperacionCompraResumenResponse() {
    }

    public OperacionCompraResumenResponse(Long operacionId, OperacionCompraOrigen origen,
            LocalDateTime fechaOperacion, Long proveedorId, String proveedorNombre,
            Long cantidadTotal, Long totalMovimientos) {
        this.operacionId = operacionId;
        this.origen = origen;
        this.fechaOperacion = fechaOperacion;
        this.proveedorId = proveedorId;
        this.proveedorNombre = proveedorNombre;
        this.cantidadTotal = cantidadTotal;
        this.totalMovimientos = totalMovimientos;
    }

    public Long getOperacionId() {
        return operacionId;
    }

    public void setOperacionId(Long operacionId) {
        this.operacionId = operacionId;
    }

    public OperacionCompraOrigen getOrigen() {
        return origen;
    }

    public void setOrigen(OperacionCompraOrigen origen) {
        this.origen = origen;
    }

    public LocalDateTime getFechaOperacion() {
        return fechaOperacion;
    }

    public void setFechaOperacion(LocalDateTime fechaOperacion) {
        this.fechaOperacion = fechaOperacion;
    }

    public Long getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Long proveedorId) {
        this.proveedorId = proveedorId;
    }

    public String getProveedorNombre() {
        return proveedorNombre;
    }

    public void setProveedorNombre(String proveedorNombre) {
        this.proveedorNombre = proveedorNombre;
    }

    public Long getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Long cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public Long getTotalMovimientos() {
        return totalMovimientos;
    }

    public void setTotalMovimientos(Long totalMovimientos) {
        this.totalMovimientos = totalMovimientos;
    }

    public String getEstadoRegularizacion() {
        return estadoRegularizacion;
    }

    public void setEstadoRegularizacion(String estadoRegularizacion) {
        this.estadoRegularizacion = estadoRegularizacion;
    }
}
