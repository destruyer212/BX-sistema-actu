package com.factura.sistemafactura.dto.almacen.compra;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductoCompraHistorialItemResponse {

    private Long operacionCompraId;
    private String origen;
    private Long movimientoStockId;
    private String movimientoIds;
    private String almacenes;
    private Long cantidadTotal;
    private LocalDateTime fecha;
    private Long proveedorId;
    private String proveedorNombre;
    private BigDecimal precio;
    private Long registradoPorId;
    private String registradoPorNombre;
    private String observacion;

    public Long getOperacionCompraId() {
        return operacionCompraId;
    }

    public void setOperacionCompraId(Long operacionCompraId) {
        this.operacionCompraId = operacionCompraId;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public Long getMovimientoStockId() {
        return movimientoStockId;
    }

    public void setMovimientoStockId(Long movimientoStockId) {
        this.movimientoStockId = movimientoStockId;
    }

    public String getMovimientoIds() {
        return movimientoIds;
    }

    public void setMovimientoIds(String movimientoIds) {
        this.movimientoIds = movimientoIds;
    }

    public String getAlmacenes() {
        return almacenes;
    }

    public void setAlmacenes(String almacenes) {
        this.almacenes = almacenes;
    }

    public Long getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Long cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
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

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public Long getRegistradoPorId() {
        return registradoPorId;
    }

    public void setRegistradoPorId(Long registradoPorId) {
        this.registradoPorId = registradoPorId;
    }

    public String getRegistradoPorNombre() {
        return registradoPorNombre;
    }

    public void setRegistradoPorNombre(String registradoPorNombre) {
        this.registradoPorNombre = registradoPorNombre;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }
}
