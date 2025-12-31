package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ComprobanteCuotaDetalleResponse {

    private Long cuotaId;
    private Long comprobanteId;
    private String comprobanteNumero;
    private String comprobanteTipo;
    private String clienteNombre;
    private String clienteDocumento;
    private Integer nroCuota;
    private String estado;
    private LocalDate fechaVencimiento;
    private BigDecimal monto;
    private LocalDate fechaPago;
    private String observacion;
    private String codigoPagoBanco;
    private String codigoPagoBancoFuente;
    private LocalDateTime codigoPagoBancoFecha;
    private Long codigoPagoBancoUsuarioId;
    private String codigoPagoBancoUsuarioNombre;
    private String origenDeuda;
    private String origenReal;
    private Long letraId;

    public Long getCuotaId() {
        return cuotaId;
    }

    public void setCuotaId(Long cuotaId) {
        this.cuotaId = cuotaId;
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

    public String getComprobanteTipo() {
        return comprobanteTipo;
    }

    public void setComprobanteTipo(String comprobanteTipo) {
        this.comprobanteTipo = comprobanteTipo;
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

    public Integer getNroCuota() {
        return nroCuota;
    }

    public void setNroCuota(Integer nroCuota) {
        this.nroCuota = nroCuota;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public String getCodigoPagoBanco() {
        return codigoPagoBanco;
    }

    public void setCodigoPagoBanco(String codigoPagoBanco) {
        this.codigoPagoBanco = codigoPagoBanco;
    }

    public String getCodigoPagoBancoFuente() {
        return codigoPagoBancoFuente;
    }

    public void setCodigoPagoBancoFuente(String codigoPagoBancoFuente) {
        this.codigoPagoBancoFuente = codigoPagoBancoFuente;
    }

    public LocalDateTime getCodigoPagoBancoFecha() {
        return codigoPagoBancoFecha;
    }

    public void setCodigoPagoBancoFecha(LocalDateTime codigoPagoBancoFecha) {
        this.codigoPagoBancoFecha = codigoPagoBancoFecha;
    }

    public Long getCodigoPagoBancoUsuarioId() {
        return codigoPagoBancoUsuarioId;
    }

    public void setCodigoPagoBancoUsuarioId(Long codigoPagoBancoUsuarioId) {
        this.codigoPagoBancoUsuarioId = codigoPagoBancoUsuarioId;
    }

    public String getCodigoPagoBancoUsuarioNombre() {
        return codigoPagoBancoUsuarioNombre;
    }

    public void setCodigoPagoBancoUsuarioNombre(String codigoPagoBancoUsuarioNombre) {
        this.codigoPagoBancoUsuarioNombre = codigoPagoBancoUsuarioNombre;
    }

    public String getOrigenDeuda() {
        return origenDeuda;
    }

    public void setOrigenDeuda(String origenDeuda) {
        this.origenDeuda = origenDeuda;
    }

    public String getOrigenReal() {
        return origenReal;
    }

    public void setOrigenReal(String origenReal) {
        this.origenReal = origenReal;
    }

    public Long getLetraId() {
        return letraId;
    }

    public void setLetraId(Long letraId) {
        this.letraId = letraId;
    }
}
