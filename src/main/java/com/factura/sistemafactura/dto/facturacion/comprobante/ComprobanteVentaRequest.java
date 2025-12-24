package com.factura.sistemafactura.dto.facturacion.comprobante;

import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public class ComprobanteVentaRequest {
    @NotNull
    private TipoComprobanteVenta tipo;
    private String serie;
    @NotNull
    private Long clienteId;
    @NotNull
    private Long almacenId;
    private Long notaPedidoId;
    @NotNull
    private Long tipoMovimientoId;
    @NotEmpty
    @Valid
    private List<ComprobanteVentaDetalleRequest> detalles;
    @NotNull
    private BigDecimal subtotal;
    @NotNull
    private BigDecimal igv;
    @NotNull
    private BigDecimal total;

    public TipoComprobanteVenta getTipo() {
        return tipo;
    }

    public void setTipo(TipoComprobanteVenta tipo) {
        this.tipo = tipo;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Long getNotaPedidoId() {
        return notaPedidoId;
    }

    public void setNotaPedidoId(Long notaPedidoId) {
        this.notaPedidoId = notaPedidoId;
    }

    public Long getTipoMovimientoId() {
        return tipoMovimientoId;
    }

    public void setTipoMovimientoId(Long tipoMovimientoId) {
        this.tipoMovimientoId = tipoMovimientoId;
    }

    public List<ComprobanteVentaDetalleRequest> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobanteVentaDetalleRequest> detalles) {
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
