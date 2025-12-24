package com.factura.sistemafactura.dto.facturacion.notas.credito;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public class NotaCreditoRequest {
    private String serie;
    @NotNull
    private Long comprobanteId;
    @NotNull
    private Long tipoMovimientoId;
    @NotNull
    private String motivoCodigo;
    @NotNull
    private String motivoDescripcion;
    @NotEmpty
    @Valid
    private List<NotaCreditoDetalleRequest> detalles;
    @NotNull
    private BigDecimal subtotal;
    @NotNull
    private BigDecimal igv;
    @NotNull
    private BigDecimal total;

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public Long getTipoMovimientoId() {
        return tipoMovimientoId;
    }

    public void setTipoMovimientoId(Long tipoMovimientoId) {
        this.tipoMovimientoId = tipoMovimientoId;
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

    public List<NotaCreditoDetalleRequest> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaCreditoDetalleRequest> detalles) {
        this.detalles = detalles;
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
}
