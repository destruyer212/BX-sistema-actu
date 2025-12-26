package com.factura.sistemafactura.dto.inventario.matriz;

public class InventarioMatrizCeldaResponse {
    private Long almacenId;
    private Integer stock;
    private Integer nuevoStock;
    private String estado;
    private boolean fueraVentana;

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

    public Integer getNuevoStock() {
        return nuevoStock;
    }

    public void setNuevoStock(Integer nuevoStock) {
        this.nuevoStock = nuevoStock;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public boolean isFueraVentana() {
        return fueraVentana;
    }

    public void setFueraVentana(boolean fueraVentana) {
        this.fueraVentana = fueraVentana;
    }
}
