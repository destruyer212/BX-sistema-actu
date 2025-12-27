package com.factura.sistemafactura.dto.almacen.productos;

import java.util.List;

public class ProductoStockAjusteRequest {

    private List<ProductoStockAjusteItemRequest> items;

    public List<ProductoStockAjusteItemRequest> getItems() {
        return items;
    }

    public void setItems(List<ProductoStockAjusteItemRequest> items) {
        this.items = items;
    }
}
