package com.factura.sistemafactura.dto.inventario.aprobacion;

public class InventarioConfirmarErrorResponse {
    private Long movimientoStockId;
    private Long productoId;
    private Long almacenId;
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

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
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
