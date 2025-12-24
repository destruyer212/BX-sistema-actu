package com.factura.sistemafactura.dto.inventario.jobs;

public class InventarioJobErrorResponse {
    private Long movimientoStockId;
    private Long productoId;
    private String producto;
    private String mensaje;

    public Long getMovimientoStockId() {
        return movimientoStockId;
    }

    public void setMovimientoStockId(Long movimientoStockId) {
        this.movimientoStockId = movimientoStockId;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getProducto() {
        return producto;
    }

    public void setProducto(String producto) {
        this.producto = producto;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
