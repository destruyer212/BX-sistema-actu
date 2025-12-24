package com.factura.sistemafactura.dto.inventario.pendientes;

public class InventarioPendienteDetalleResponse {
    private Long productoId;
    private String sku;
    private String nombre;
    private Integer stockAnterior;
    private Integer stockContado;
    private Integer diferencia;
    private String estadoDetalle;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getStockAnterior() {
        return stockAnterior;
    }

    public void setStockAnterior(Integer stockAnterior) {
        this.stockAnterior = stockAnterior;
    }

    public Integer getStockContado() {
        return stockContado;
    }

    public void setStockContado(Integer stockContado) {
        this.stockContado = stockContado;
    }

    public Integer getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(Integer diferencia) {
        this.diferencia = diferencia;
    }

    public String getEstadoDetalle() {
        return estadoDetalle;
    }

    public void setEstadoDetalle(String estadoDetalle) {
        this.estadoDetalle = estadoDetalle;
    }
}
