package com.factura.sistemafactura.dto.facturacion.comprobante;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class NotaPedidoListadoResponse {
    private Long id;
    private String numero;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaAprobacion;
    private String clienteNombre;
    private String estado;
    private BigDecimal total;
    private String vendedorNombre;
    private String creadoPorNombre;
    private String aprobadoPorNombre;
    private boolean tieneComprobante;
    private String comprobanteNumero;
    private Long comprobanteBorradorId;
    private Long comprobanteId;
    private String comprobanteEstado;
    private boolean ventaConfirmada;
    private LocalDateTime fechaVentaConfirmada;
    private String ventaConfirmadaPorNombre;
    private boolean tieneComprobanteActivo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaAprobacion() {
        return fechaAprobacion;
    }

    public void setFechaAprobacion(LocalDateTime fechaAprobacion) {
        this.fechaAprobacion = fechaAprobacion;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getVendedorNombre() {
        return vendedorNombre;
    }

    public void setVendedorNombre(String vendedorNombre) {
        this.vendedorNombre = vendedorNombre;
    }

    public String getCreadoPorNombre() {
        return creadoPorNombre;
    }

    public void setCreadoPorNombre(String creadoPorNombre) {
        this.creadoPorNombre = creadoPorNombre;
    }

    public String getAprobadoPorNombre() {
        return aprobadoPorNombre;
    }

    public void setAprobadoPorNombre(String aprobadoPorNombre) {
        this.aprobadoPorNombre = aprobadoPorNombre;
    }

    public boolean isTieneComprobante() {
        return tieneComprobante;
    }

    public void setTieneComprobante(boolean tieneComprobante) {
        this.tieneComprobante = tieneComprobante;
    }

    public String getComprobanteNumero() {
        return comprobanteNumero;
    }

    public void setComprobanteNumero(String comprobanteNumero) {
        this.comprobanteNumero = comprobanteNumero;
    }

    public Long getComprobanteBorradorId() {
        return comprobanteBorradorId;
    }

    public void setComprobanteBorradorId(Long comprobanteBorradorId) {
        this.comprobanteBorradorId = comprobanteBorradorId;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getComprobanteEstado() {
        return comprobanteEstado;
    }

    public void setComprobanteEstado(String comprobanteEstado) {
        this.comprobanteEstado = comprobanteEstado;
    }

    public boolean isVentaConfirmada() {
        return ventaConfirmada;
    }

    public void setVentaConfirmada(boolean ventaConfirmada) {
        this.ventaConfirmada = ventaConfirmada;
    }

    public LocalDateTime getFechaVentaConfirmada() {
        return fechaVentaConfirmada;
    }

    public void setFechaVentaConfirmada(LocalDateTime fechaVentaConfirmada) {
        this.fechaVentaConfirmada = fechaVentaConfirmada;
    }

    public String getVentaConfirmadaPorNombre() {
        return ventaConfirmadaPorNombre;
    }

    public void setVentaConfirmadaPorNombre(String ventaConfirmadaPorNombre) {
        this.ventaConfirmadaPorNombre = ventaConfirmadaPorNombre;
    }

    public boolean isTieneComprobanteActivo() {
        return tieneComprobanteActivo;
    }

    public void setTieneComprobanteActivo(boolean tieneComprobanteActivo) {
        this.tieneComprobanteActivo = tieneComprobanteActivo;
    }
}
