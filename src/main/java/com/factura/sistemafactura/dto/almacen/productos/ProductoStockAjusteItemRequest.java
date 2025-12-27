package com.factura.sistemafactura.dto.almacen.productos;

public class ProductoStockAjusteItemRequest {

    private Long almacenId;
    private Integer stockFinal;

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Integer getStockFinal() {
        return stockFinal;
    }

    public void setStockFinal(Integer stockFinal) {
        this.stockFinal = stockFinal;
    }
}
