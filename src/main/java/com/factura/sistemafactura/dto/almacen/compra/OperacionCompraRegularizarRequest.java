package com.factura.sistemafactura.dto.almacen.compra;

import java.math.BigDecimal;
import java.util.List;

public class OperacionCompraRegularizarRequest {

    private Long proveedorId;
    private BigDecimal costoUnitario;
    private List<OperacionCompraRegularizarItemRequest> items;
    private List<String> comprobantes;
    private String observacion;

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

    public List<OperacionCompraRegularizarItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OperacionCompraRegularizarItemRequest> items) {
        this.items = items;
    }

    public List<String> getComprobantes() {
        return comprobantes;
    }

    public void setComprobantes(List<String> comprobantes) {
        this.comprobantes = comprobantes;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }
}
