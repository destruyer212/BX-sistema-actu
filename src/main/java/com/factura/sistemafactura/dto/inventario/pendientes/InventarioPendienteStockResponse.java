package com.factura.sistemafactura.dto.inventario.pendientes;

public class InventarioPendienteStockResponse {
    private Long almacenId;
    private Integer stock;

    public InventarioPendienteStockResponse() {
    }

    public InventarioPendienteStockResponse(Long almacenId, Integer stock) {
        this.almacenId = almacenId;
        this.stock = stock;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
