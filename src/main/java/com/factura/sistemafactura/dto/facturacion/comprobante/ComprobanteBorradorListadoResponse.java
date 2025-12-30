package com.factura.sistemafactura.dto.facturacion.comprobante;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ComprobanteBorradorListadoResponse {

    private Long id;
    private String tipo;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long clienteId;
    private String clienteNombre;
    private String clienteDocumento;
    private String clienteDocTipo;
    private String clienteDocNro;
    private String funcionarioNombre;
    private LocalDateTime fechaEmision;
    private LocalDateTime fechaBorrador;
    private LocalDateTime fechaEmisionReal;
    private LocalDateTime fechaAnulacion;
    private String sunatEstado;
    private String sunatMensaje;
    private LocalDateTime fechaEnvioSunat;
    private LocalDateTime fechaRespuestaSunat;
    private String sunatBajaEstado;
    private String sunatBajaTicket;
    private String sunatBajaMensaje;
    private LocalDateTime fechaEnvioBaja;
    private LocalDateTime fechaRespuestaBaja;
    private String formaPago;
    private String tipoPago;
    private LocalDate fechaVencimiento;
    private Integer cuotas;
    private Integer frecuenciaDias;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private String usuarioNombre;
    private String creadoPorNombre;
    private String aprobadoPorNombre;
    private String notaPedidoNumero;
    private String estado;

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

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    public String getClienteDocTipo() {
        return clienteDocTipo;
    }

    public void setClienteDocTipo(String clienteDocTipo) {
        this.clienteDocTipo = clienteDocTipo;
    }

    public String getClienteDocNro() {
        return clienteDocNro;
    }

    public void setClienteDocNro(String clienteDocNro) {
        this.clienteDocNro = clienteDocNro;
    }

    public String getFuncionarioNombre() {
        return funcionarioNombre;
    }

    public void setFuncionarioNombre(String funcionarioNombre) {
        this.funcionarioNombre = funcionarioNombre;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public LocalDateTime getFechaBorrador() {
        return fechaBorrador;
    }

    public void setFechaBorrador(LocalDateTime fechaBorrador) {
        this.fechaBorrador = fechaBorrador;
    }

    public LocalDateTime getFechaEmisionReal() {
        return fechaEmisionReal;
    }

    public void setFechaEmisionReal(LocalDateTime fechaEmisionReal) {
        this.fechaEmisionReal = fechaEmisionReal;
    }

    public LocalDateTime getFechaAnulacion() {
        return fechaAnulacion;
    }

    public void setFechaAnulacion(LocalDateTime fechaAnulacion) {
        this.fechaAnulacion = fechaAnulacion;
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

    public LocalDateTime getFechaEnvioSunat() {
        return fechaEnvioSunat;
    }

    public void setFechaEnvioSunat(LocalDateTime fechaEnvioSunat) {
        this.fechaEnvioSunat = fechaEnvioSunat;
    }

    public LocalDateTime getFechaRespuestaSunat() {
        return fechaRespuestaSunat;
    }

    public void setFechaRespuestaSunat(LocalDateTime fechaRespuestaSunat) {
        this.fechaRespuestaSunat = fechaRespuestaSunat;
    }

    public String getSunatBajaEstado() {
        return sunatBajaEstado;
    }

    public void setSunatBajaEstado(String sunatBajaEstado) {
        this.sunatBajaEstado = sunatBajaEstado;
    }

    public String getSunatBajaTicket() {
        return sunatBajaTicket;
    }

    public void setSunatBajaTicket(String sunatBajaTicket) {
        this.sunatBajaTicket = sunatBajaTicket;
    }

    public String getSunatBajaMensaje() {
        return sunatBajaMensaje;
    }

    public void setSunatBajaMensaje(String sunatBajaMensaje) {
        this.sunatBajaMensaje = sunatBajaMensaje;
    }

    public LocalDateTime getFechaEnvioBaja() {
        return fechaEnvioBaja;
    }

    public void setFechaEnvioBaja(LocalDateTime fechaEnvioBaja) {
        this.fechaEnvioBaja = fechaEnvioBaja;
    }

    public LocalDateTime getFechaRespuestaBaja() {
        return fechaRespuestaBaja;
    }

    public void setFechaRespuestaBaja(LocalDateTime fechaRespuestaBaja) {
        this.fechaRespuestaBaja = fechaRespuestaBaja;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(String formaPago) {
        this.formaPago = formaPago;
    }

    public String getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(String tipoPago) {
        this.tipoPago = tipoPago;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public Integer getCuotas() {
        return cuotas;
    }

    public void setCuotas(Integer cuotas) {
        this.cuotas = cuotas;
    }

    public Integer getFrecuenciaDias() {
        return frecuenciaDias;
    }

    public void setFrecuenciaDias(Integer frecuenciaDias) {
        this.frecuenciaDias = frecuenciaDias;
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

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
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

    public String getNotaPedidoNumero() {
        return notaPedidoNumero;
    }

    public void setNotaPedidoNumero(String notaPedidoNumero) {
        this.notaPedidoNumero = notaPedidoNumero;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
