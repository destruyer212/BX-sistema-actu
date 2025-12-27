package com.factura.sistemafactura.dto.almacen.productos;

import java.util.List;

public class ProductoStockIngresoResponse {

    private Long productoId;
    private int totalItems;
    private int procesados;
    private List<ProductoStockIngresoItemResponse> itemsProcesados;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public int getProcesados() {
        return procesados;
    }

    public void setProcesados(int procesados) {
        this.procesados = procesados;
    }

    public List<ProductoStockIngresoItemResponse> getItemsProcesados() {
        return itemsProcesados;
    }

    public void setItemsProcesados(List<ProductoStockIngresoItemResponse> itemsProcesados) {
        this.itemsProcesados = itemsProcesados;
    }
}
