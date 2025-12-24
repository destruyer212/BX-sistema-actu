package com.factura.sistemafactura.dto.almacen.stock;

public class StockPorAlmacenResponse {
    private Long almacenId;
    private String almacen;
    private Integer stock;

    public StockPorAlmacenResponse() {
    }

    public StockPorAlmacenResponse(Long almacenId, String almacen, Integer stock) {
        this.almacenId = almacenId;
        this.almacen = almacen;
        this.stock = stock;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public String getAlmacen() {
        return almacen;
    }

    public void setAlmacen(String almacen) {
        this.almacen = almacen;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
