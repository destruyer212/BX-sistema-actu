package com.factura.sistemafactura.dto.almacen.productos;

public class ProductoStockAlmacenResponse {
    private Long almacenId;
    private String almacenNombre;
    private Integer stockActual;
    private String estado;

    public ProductoStockAlmacenResponse() {
    }

    public ProductoStockAlmacenResponse(Long almacenId, String almacenNombre, Integer stockActual, String estado) {
        this.almacenId = almacenId;
        this.almacenNombre = almacenNombre;
        this.stockActual = stockActual;
        this.estado = estado;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public String getAlmacenNombre() {
        return almacenNombre;
    }

    public void setAlmacenNombre(String almacenNombre) {
        this.almacenNombre = almacenNombre;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer stockActual) {
        this.stockActual = stockActual;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
