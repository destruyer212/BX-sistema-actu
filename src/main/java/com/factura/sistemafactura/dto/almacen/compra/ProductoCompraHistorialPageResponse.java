package com.factura.sistemafactura.dto.almacen.compra;

import java.util.List;

public class ProductoCompraHistorialPageResponse {

    private Long productoId;
    private int page;
    private int size;
    private long total;
    private int totalPages;
    private List<ProductoCompraHistorialItemResponse> items;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public List<ProductoCompraHistorialItemResponse> getItems() {
        return items;
    }

    public void setItems(List<ProductoCompraHistorialItemResponse> items) {
        this.items = items;
    }
}
