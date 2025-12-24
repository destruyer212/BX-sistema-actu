package com.factura.sistemafactura.dto.almacen.stock;

public class StockSimpleResponse {
    private Long productoId;
    private Long almacenId;
    private Integer stock;

    public StockSimpleResponse() {
    }

    public StockSimpleResponse(Long productoId, Long almacenId, Integer stock) {
        this.productoId = productoId;
        this.almacenId = almacenId;
        this.stock = stock;
    }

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

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
