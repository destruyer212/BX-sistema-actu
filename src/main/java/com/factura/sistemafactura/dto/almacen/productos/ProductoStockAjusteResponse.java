package com.factura.sistemafactura.dto.almacen.productos;

import java.util.List;

public class ProductoStockAjusteResponse {

    private int totalItems;
    private int ajustados;
    private List<ProductoStockAjusteItemResponse> items;

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public int getAjustados() {
        return ajustados;
    }

    public void setAjustados(int ajustados) {
        this.ajustados = ajustados;
    }

    public List<ProductoStockAjusteItemResponse> getItems() {
        return items;
    }

    public void setItems(List<ProductoStockAjusteItemResponse> items) {
        this.items = items;
    }
}
