package com.factura.sistemafactura.dto.facturacion.comprobante;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class NotaPedidoResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long clienteId;
    private String clienteNombre;
    private Long clienteTipoId;
    private String clienteDocumento;
    private String clienteTipoPersonaCodigo;
    private String clienteRuc;
    private String clienteDireccion;
    private String estado;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private LocalDateTime fechaCreacion;
    private String creadoPorNombre;
    private String aprobadoPorNombre;
    private boolean ventaConfirmada;
    private LocalDateTime fechaVentaConfirmada;
    private Long ventaConfirmadaPorId;
    private String ventaConfirmadaPorNombre;
    private String motivoVentaConfirmada;
    private List<NotaPedidoDetalleResponse> detalles;
    private String ajusteTipo;
    private String ajusteForma;
    private BigDecimal ajusteValor;
    private BigDecimal ajusteMonto;
    private Long funcionarioId;
    private String vendedorNombre;
    private boolean tieneComprobante;
    private String comprobanteNumero;
    private Long comprobanteEmitidoId;
    private Long comprobanteBorradorId;
    private ComprobanteVentaResponse comprobanteBorrador;
    private String comprobanteEstado;
    private Long comprobanteId;
    private boolean tieneComprobanteActivo;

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

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public Long getClienteTipoId() {
        return clienteTipoId;
    }

    public void setClienteTipoId(Long clienteTipoId) {
        this.clienteTipoId = clienteTipoId;
    }

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    public String getClienteTipoPersonaCodigo() {
        return clienteTipoPersonaCodigo;
    }

    public void setClienteTipoPersonaCodigo(String clienteTipoPersonaCodigo) {
        this.clienteTipoPersonaCodigo = clienteTipoPersonaCodigo;
    }

    public String getClienteRuc() {
        return clienteRuc;
    }

    public void setClienteRuc(String clienteRuc) {
        this.clienteRuc = clienteRuc;
    }

    public String getClienteDireccion() {
        return clienteDireccion;
    }

    public void setClienteDireccion(String clienteDireccion) {
        this.clienteDireccion = clienteDireccion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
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

    public Long getVentaConfirmadaPorId() {
        return ventaConfirmadaPorId;
    }

    public void setVentaConfirmadaPorId(Long ventaConfirmadaPorId) {
        this.ventaConfirmadaPorId = ventaConfirmadaPorId;
    }

    public String getVentaConfirmadaPorNombre() {
        return ventaConfirmadaPorNombre;
    }

    public void setVentaConfirmadaPorNombre(String ventaConfirmadaPorNombre) {
        this.ventaConfirmadaPorNombre = ventaConfirmadaPorNombre;
    }

    public String getMotivoVentaConfirmada() {
        return motivoVentaConfirmada;
    }

    public void setMotivoVentaConfirmada(String motivoVentaConfirmada) {
        this.motivoVentaConfirmada = motivoVentaConfirmada;
    }

    public List<NotaPedidoDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaPedidoDetalleResponse> detalles) {
        this.detalles = detalles;
    }

    public String getAjusteTipo() {
        return ajusteTipo;
    }

    public void setAjusteTipo(String ajusteTipo) {
        this.ajusteTipo = ajusteTipo;
    }

    public String getAjusteForma() {
        return ajusteForma;
    }

    public void setAjusteForma(String ajusteForma) {
        this.ajusteForma = ajusteForma;
    }

    public BigDecimal getAjusteValor() {
        return ajusteValor;
    }

    public void setAjusteValor(BigDecimal ajusteValor) {
        this.ajusteValor = ajusteValor;
    }

    public BigDecimal getAjusteMonto() {
        return ajusteMonto;
    }

    public void setAjusteMonto(BigDecimal ajusteMonto) {
        this.ajusteMonto = ajusteMonto;
    }

    public Long getFuncionarioId() {
        return funcionarioId;
    }

    public void setFuncionarioId(Long funcionarioId) {
        this.funcionarioId = funcionarioId;
    }

    public String getVendedorNombre() {
        return vendedorNombre;
    }

    public void setVendedorNombre(String vendedorNombre) {
        this.vendedorNombre = vendedorNombre;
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

    public Long getComprobanteEmitidoId() {
        return comprobanteEmitidoId;
    }

    public void setComprobanteEmitidoId(Long comprobanteEmitidoId) {
        this.comprobanteEmitidoId = comprobanteEmitidoId;
    }

    public Long getComprobanteBorradorId() {
        return comprobanteBorradorId;
    }

    public void setComprobanteBorradorId(Long comprobanteBorradorId) {
        this.comprobanteBorradorId = comprobanteBorradorId;
    }

    public ComprobanteVentaResponse getComprobanteBorrador() {
        return comprobanteBorrador;
    }

    public void setComprobanteBorrador(ComprobanteVentaResponse comprobanteBorrador) {
        this.comprobanteBorrador = comprobanteBorrador;
    }

    public String getComprobanteEstado() {
        return comprobanteEstado;
    }

    public void setComprobanteEstado(String comprobanteEstado) {
        this.comprobanteEstado = comprobanteEstado;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public boolean isTieneComprobanteActivo() {
        return tieneComprobanteActivo;
    }

    public void setTieneComprobanteActivo(boolean tieneComprobanteActivo) {
        this.tieneComprobanteActivo = tieneComprobanteActivo;
    }
}
