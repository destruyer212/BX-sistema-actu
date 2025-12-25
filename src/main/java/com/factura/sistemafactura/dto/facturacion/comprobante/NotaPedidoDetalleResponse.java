package com.factura.sistemafactura.dto.facturacion.comprobante;

import com.factura.sistemafactura.dto.almacen.stock.StockPorAlmacenResponse;
import java.math.BigDecimal;
import java.util.List;

public class NotaPedidoDetalleResponse {
    private Long productoId;
    private String productoNombre;
    private String productoSku;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal precioUnitarioFinal;
    private BigDecimal precioBase;
    private String precioTipo;
    private BigDecimal total;
    private BigDecimal subtotalItem;
    private BigDecimal igvItem;
    private BigDecimal totalItem;
    private BigDecimal igvPorcentaje;
    private Boolean precioIncluyeIgv;
    private String descuentoTipo;
    private BigDecimal descuentoValor;
    private String incrementoTipo;
    private BigDecimal incrementoValor;
    private BigDecimal ajusteMonto;
    private BigDecimal totalAjustado;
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

    public BigDecimal getPrecioUnitarioFinal() {
        return precioUnitarioFinal;
    }

    public void setPrecioUnitarioFinal(BigDecimal precioUnitarioFinal) {
        this.precioUnitarioFinal = precioUnitarioFinal;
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

    public BigDecimal getSubtotalItem() {
        return subtotalItem;
    }

    public void setSubtotalItem(BigDecimal subtotalItem) {
        this.subtotalItem = subtotalItem;
    }

    public BigDecimal getIgvItem() {
        return igvItem;
    }

    public void setIgvItem(BigDecimal igvItem) {
        this.igvItem = igvItem;
    }

    public BigDecimal getTotalItem() {
        return totalItem;
    }

    public void setTotalItem(BigDecimal totalItem) {
        this.totalItem = totalItem;
    }

    public BigDecimal getIgvPorcentaje() {
        return igvPorcentaje;
    }

    public void setIgvPorcentaje(BigDecimal igvPorcentaje) {
        this.igvPorcentaje = igvPorcentaje;
    }

    public Boolean getPrecioIncluyeIgv() {
        return precioIncluyeIgv;
    }

    public void setPrecioIncluyeIgv(Boolean precioIncluyeIgv) {
        this.precioIncluyeIgv = precioIncluyeIgv;
    }

    public String getDescuentoTipo() {
        return descuentoTipo;
    }

    public void setDescuentoTipo(String descuentoTipo) {
        this.descuentoTipo = descuentoTipo;
    }

    public BigDecimal getDescuentoValor() {
        return descuentoValor;
    }

    public void setDescuentoValor(BigDecimal descuentoValor) {
        this.descuentoValor = descuentoValor;
    }

    public String getIncrementoTipo() {
        return incrementoTipo;
    }

    public void setIncrementoTipo(String incrementoTipo) {
        this.incrementoTipo = incrementoTipo;
    }

    public BigDecimal getIncrementoValor() {
        return incrementoValor;
    }

    public void setIncrementoValor(BigDecimal incrementoValor) {
        this.incrementoValor = incrementoValor;
    }

    public BigDecimal getAjusteMonto() {
        return ajusteMonto;
    }

    public void setAjusteMonto(BigDecimal ajusteMonto) {
        this.ajusteMonto = ajusteMonto;
    }

    public BigDecimal getTotalAjustado() {
        return totalAjustado;
    }

    public void setTotalAjustado(BigDecimal totalAjustado) {
        this.totalAjustado = totalAjustado;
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
