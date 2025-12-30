package com.factura.sistemafactura.dto.almacen.compra;

import java.util.List;

public class ProductoCompraHistorialResponse {

    private Long productoId;
    private int limit;
    private int offset;
    private boolean hasMore;
    private List<ProductoCompraHistorialItemResponse> items;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    public int getOffset() {
        return offset;
    }

    public void setOffset(int offset) {
        this.offset = offset;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public void setHasMore(boolean hasMore) {
        this.hasMore = hasMore;
    }

    public List<ProductoCompraHistorialItemResponse> getItems() {
        return items;
    }

    public void setItems(List<ProductoCompraHistorialItemResponse> items) {
        this.items = items;
    }
}
