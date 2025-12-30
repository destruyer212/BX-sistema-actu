package com.factura.sistemafactura.dto.almacen.compra;

import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import java.time.LocalDateTime;
import java.util.List;

public class OperacionCompraDetalleResponse {

    private Long operacionId;
    private OperacionCompraOrigen origen;
    private LocalDateTime fechaOperacion;
    private Long proveedorId;
    private String proveedorNombre;
    private String estadoRegularizacion;
    private LocalDateTime fechaRegularizacion;
    private String observacion;
    private Long cantidadTotal;
    private List<OperacionCompraMovimientoResponse> movimientos;
    private List<String> comprobantes;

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

    public String getEstadoRegularizacion() {
        return estadoRegularizacion;
    }

    public void setEstadoRegularizacion(String estadoRegularizacion) {
        this.estadoRegularizacion = estadoRegularizacion;
    }

    public LocalDateTime getFechaRegularizacion() {
        return fechaRegularizacion;
    }

    public void setFechaRegularizacion(LocalDateTime fechaRegularizacion) {
        this.fechaRegularizacion = fechaRegularizacion;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public Long getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Long cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public List<OperacionCompraMovimientoResponse> getMovimientos() {
        return movimientos;
    }

    public void setMovimientos(List<OperacionCompraMovimientoResponse> movimientos) {
        this.movimientos = movimientos;
    }

    public List<String> getComprobantes() {
        return comprobantes;
    }

    public void setComprobantes(List<String> comprobantes) {
        this.comprobantes = comprobantes;
    }
}
