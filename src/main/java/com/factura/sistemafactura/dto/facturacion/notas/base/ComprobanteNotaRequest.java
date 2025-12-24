package com.factura.sistemafactura.dto.facturacion.notas.base;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;

import java.math.BigDecimal;
import java.util.List;

public class ComprobanteNotaRequest {

    private Long id;
    private Long comprobanteId;
    private String motivo;
    private EstadoComprobanteNota estado;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private List<ComprobanteNotaDetalleRequest> detalles;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public EstadoComprobanteNota getEstado() {
        return estado;
    }

    public void setEstado(EstadoComprobanteNota estado) {
        this.estado = estado;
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

    public List<ComprobanteNotaDetalleRequest> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobanteNotaDetalleRequest> detalles) {
        this.detalles = detalles;
    }
}
