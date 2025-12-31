package com.factura.sistemafactura.dto.facturacion.facturasantiguas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FacturaAntiguaDetalleDTO {

    private Integer comprobanteId;
    private String serieComprob;
    private String numComprob;
    private LocalDateTime fechaEmision;

    private Integer numItem;
    private Integer productoId;
    private String descripcionItem;
    private String codInventario;

    private Integer cantItem;

    private BigDecimal precioUniItemSinIgv;
    private BigDecimal igvItem;
    private BigDecimal precioUniItem;

    private BigDecimal subTotalItem;
    private BigDecimal igvTotalItem;
    private BigDecimal totalItem;

    public Integer getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Integer comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getSerieComprob() {
        return serieComprob;
    }

    public void setSerieComprob(String serieComprob) {
        this.serieComprob = serieComprob;
    }

    public String getNumComprob() {
        return numComprob;
    }

    public void setNumComprob(String numComprob) {
        this.numComprob = numComprob;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public Integer getNumItem() {
        return numItem;
    }

    public void setNumItem(Integer numItem) {
        this.numItem = numItem;
    }

    public Integer getProductoId() {
        return productoId;
    }

    public void setProductoId(Integer productoId) {
        this.productoId = productoId;
    }

    public String getDescripcionItem() {
        return descripcionItem;
    }

    public void setDescripcionItem(String descripcionItem) {
        this.descripcionItem = descripcionItem;
    }

    public String getCodInventario() {
        return codInventario;
    }

    public void setCodInventario(String codInventario) {
        this.codInventario = codInventario;
    }

    public Integer getCantItem() {
        return cantItem;
    }

    public void setCantItem(Integer cantItem) {
        this.cantItem = cantItem;
    }

    public BigDecimal getPrecioUniItemSinIgv() {
        return precioUniItemSinIgv;
    }

    public void setPrecioUniItemSinIgv(BigDecimal precioUniItemSinIgv) {
        this.precioUniItemSinIgv = precioUniItemSinIgv;
    }

    public BigDecimal getIgvItem() {
        return igvItem;
    }

    public void setIgvItem(BigDecimal igvItem) {
        this.igvItem = igvItem;
    }

    public BigDecimal getPrecioUniItem() {
        return precioUniItem;
    }

    public void setPrecioUniItem(BigDecimal precioUniItem) {
        this.precioUniItem = precioUniItem;
    }

    public BigDecimal getSubTotalItem() {
        return subTotalItem;
    }

    public void setSubTotalItem(BigDecimal subTotalItem) {
        this.subTotalItem = subTotalItem;
    }

    public BigDecimal getIgvTotalItem() {
        return igvTotalItem;
    }

    public void setIgvTotalItem(BigDecimal igvTotalItem) {
        this.igvTotalItem = igvTotalItem;
    }

    public BigDecimal getTotalItem() {
        return totalItem;
    }

    public void setTotalItem(BigDecimal totalItem) {
        this.totalItem = totalItem;
    }
}
