package com.factura.sistemafactura.dto.facturacion.notas.credito;

import com.factura.sistemafactura.entity.enums.SunatEstado;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class NotaCreditoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long comprobanteId;
    private Long almacenId;
    private String motivoCodigo;
    private String motivoDescripcion;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private SunatEstado sunatEstado;
    private LocalDateTime fechaEmision;
    private List<NotaCreditoDetalleResponse> detalles;
    private List<Long> movimientoStockIds;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Integer getCorrelativo() {
        return correlativo;
    }

    public void setCorrelativo(Integer correlativo) {
        this.correlativo = correlativo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public String getMotivoCodigo() {
        return motivoCodigo;
    }

    public void setMotivoCodigo(String motivoCodigo) {
        this.motivoCodigo = motivoCodigo;
    }

    public String getMotivoDescripcion() {
        return motivoDescripcion;
    }

    public void setMotivoDescripcion(String motivoDescripcion) {
        this.motivoDescripcion = motivoDescripcion;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public void setIgv(BigDecimal igv) {
        this.igv = igv;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public SunatEstado getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstado sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public List<NotaCreditoDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaCreditoDetalleResponse> detalles) {
        this.detalles = detalles;
    }

    public List<Long> getMovimientoStockIds() {
        return movimientoStockIds;
    }

    public void setMovimientoStockIds(List<Long> movimientoStockIds) {
        this.movimientoStockIds = movimientoStockIds;
    }
}
