package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.SunatEstado;
import com.factura.sistemafactura.entity.TipoComprobanteVenta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ComprobanteVentaResponse {
    private Long id;
    private TipoComprobanteVenta tipo;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long clienteId;
    private Long almacenId;
    private Long notaPedidoId;
    private EstadoComprobanteVenta estado;
    private SunatEstado sunatEstado;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private BigDecimal ajusteMonto;
    private LocalDateTime fechaEmision;
    private List<ComprobanteVentaDetalleResponse> detalles;
    private List<Long> movimientoStockIds;
    private Long vendedorFuncionarioId;
    private String vendedorNombre;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public EstadoComprobanteVenta getEstado() {
        return estado;
    }

    public void setEstado(EstadoComprobanteVenta estado) {
        this.estado = estado;
    }

    public SunatEstado getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstado sunatEstado) {
        this.sunatEstado = sunatEstado;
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

    public BigDecimal getAjusteMonto() {
        return ajusteMonto;
    }

    public void setAjusteMonto(BigDecimal ajusteMonto) {
        this.ajusteMonto = ajusteMonto;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public List<ComprobanteVentaDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobanteVentaDetalleResponse> detalles) {
        this.detalles = detalles;
    }

    public List<Long> getMovimientoStockIds() {
        return movimientoStockIds;
    }

    public void setMovimientoStockIds(List<Long> movimientoStockIds) {
        this.movimientoStockIds = movimientoStockIds;
    }

    public Long getVendedorFuncionarioId() {
        return vendedorFuncionarioId;
    }

    public void setVendedorFuncionarioId(Long vendedorFuncionarioId) {
        this.vendedorFuncionarioId = vendedorFuncionarioId;
    }

    public String getVendedorNombre() {
        return vendedorNombre;
    }

    public void setVendedorNombre(String vendedorNombre) {
        this.vendedorNombre = vendedorNombre;
    }
}
