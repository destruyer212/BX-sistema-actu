package com.factura.sistemafactura.dto.inventario.matriz;

public class InventarioMatrizItemRequest {
    private Long productoId;
    private Long almacenId;
    private Integer nuevoStock;
    private Boolean confirmar;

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

    public Integer getNuevoStock() {
        return nuevoStock;
    }

    public void setNuevoStock(Integer nuevoStock) {
        this.nuevoStock = nuevoStock;
    }

    public Boolean getConfirmar() {
        return confirmar;
    }

    public void setConfirmar(Boolean confirmar) {
        this.confirmar = confirmar;
    }
}
