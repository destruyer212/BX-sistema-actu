package com.factura.sistemafactura.dto;

import java.math.BigDecimal;
import java.util.List;

public class NotaPedidoDetalleResponse {
    private Long productoId;
    private String productoNombre;
    private String productoSku;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal precioBase;
    private String precioTipo;
    private BigDecimal total;
    private List<RetirosDetalleResponse> retiros;
    private List<StockPorAlmacenResponse> stockPorAlmacen;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public void setProductoNombre(String productoNombre) {
        this.productoNombre = productoNombre;
    }

    public String getProductoSku() {
        return productoSku;
    }

    public void setProductoSku(String productoSku) {
        this.productoSku = productoSku;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public BigDecimal getPrecioBase() {
        return precioBase;
    }

    public void setPrecioBase(BigDecimal precioBase) {
        this.precioBase = precioBase;
    }

    public String getPrecioTipo() {
        return precioTipo;
    }

    public void setPrecioTipo(String precioTipo) {
        this.precioTipo = precioTipo;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public List<RetirosDetalleResponse> getRetiros() {
        return retiros;
    }

    public void setRetiros(List<RetirosDetalleResponse> retiros) {
        this.retiros = retiros;
    }

    public List<StockPorAlmacenResponse> getStockPorAlmacen() {
        return stockPorAlmacen;
    }

    public void setStockPorAlmacen(List<StockPorAlmacenResponse> stockPorAlmacen) {
        this.stockPorAlmacen = stockPorAlmacen;
    }
}
