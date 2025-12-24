package com.factura.sistemafactura.dto.inventario.pendientes;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class InventarioPendienteItemRequest {
    @NotNull
    private Long productoId;
    @NotNull
    private Long almacenId;
    @NotNull
    @Min(0)
    private Integer nuevoStock;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Integer getNuevoStock() {
        return nuevoStock;
    }

    public void setNuevoStock(Integer nuevoStock) {
        this.nuevoStock = nuevoStock;
    }
}
