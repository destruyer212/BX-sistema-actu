package com.factura.sistemafactura.dto.almacen.productos;

import java.math.BigDecimal;
import java.util.List;

public class ProductoStockIngresoRequest {

    private String detalle;
    private Long proveedorId;
    private BigDecimal costoUnitario;
    private List<String> comprobantes;
    private List<ProductoStockIngresoItemRequest> items;

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Long getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Long proveedorId) {
        this.proveedorId = proveedorId;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public List<String> getComprobantes() {
        return comprobantes;
    }

    public void setComprobantes(List<String> comprobantes) {
        this.comprobantes = comprobantes;
    }

    public List<ProductoStockIngresoItemRequest> getItems() {
        return items;
    }

    public void setItems(List<ProductoStockIngresoItemRequest> items) {
        this.items = items;
    }
}
