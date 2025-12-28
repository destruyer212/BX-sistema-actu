package com.factura.sistemafactura.dto.facturacion.notas.base;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class NotaResponse {

    private Long id;
    private String tipo;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long comprobanteId;
    private String comprobanteNumero;
    private LocalDateTime comprobanteFechaEmision;
    private BigDecimal comprobanteTotal;
    private String clienteNombre;
    private String clienteDocumento;
    private String motivoCodigo;
    private String motivoDescripcion;
    private String modo;
    private Boolean afectaStock;
    private Long almacenId;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private String estado;
    private String sunatEstado;
    private String sunatMensaje;
    private String sunatWarning;
    private LocalDateTime fechaEmision;
    private List<NotaDetalleResponse> detalles;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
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

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getComprobanteNumero() {
        return comprobanteNumero;
    }

    public void setComprobanteNumero(String comprobanteNumero) {
        this.comprobanteNumero = comprobanteNumero;
    }

    public LocalDateTime getComprobanteFechaEmision() {
        return comprobanteFechaEmision;
    }

    public void setComprobanteFechaEmision(LocalDateTime comprobanteFechaEmision) {
        this.comprobanteFechaEmision = comprobanteFechaEmision;
    }

    public BigDecimal getComprobanteTotal() {
        return comprobanteTotal;
    }

    public void setComprobanteTotal(BigDecimal comprobanteTotal) {
        this.comprobanteTotal = comprobanteTotal;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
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

    public String getModo() {
        return modo;
    }

    public void setModo(String modo) {
        this.modo = modo;
    }

    public Boolean getAfectaStock() {
        return afectaStock;
    }

    public void setAfectaStock(Boolean afectaStock) {
        this.afectaStock = afectaStock;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(String sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public String getSunatWarning() {
        return sunatWarning;
    }

    public void setSunatWarning(String sunatWarning) {
        this.sunatWarning = sunatWarning;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public List<NotaDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaDetalleResponse> detalles) {
        this.detalles = detalles;
    }
}
