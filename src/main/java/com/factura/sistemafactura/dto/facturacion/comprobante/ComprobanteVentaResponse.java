package com.factura.sistemafactura.dto.facturacion.comprobante;

import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ComprobanteVentaResponse {
    private Long id;
    private TipoComprobanteVenta tipo;
    private String serie;
    private Integer correlativo;
    private String numero;
    private Long clienteId;
    private String clienteNombre;
    private String clienteDocumento;
    private String receptorNombre;
    private String receptorNumDoc;
    private Long almacenId;
    private Long notaPedidoId;
    private String notaPedidoNumero;
    private EstadoComprobanteVenta estado;
    private SunatEstado sunatEstado;
    private SunatEstado sunatBajaEstado;
    private String sunatBajaTicket;
    private String sunatBajaMensaje;
    private LocalDateTime fechaEnvioBaja;
    private LocalDateTime fechaRespuestaBaja;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private String ajusteTipo;
    private String ajusteForma;
    private BigDecimal ajusteValor;
    private BigDecimal ajusteMonto;
    private LocalDateTime fechaEmision;
    private LocalDateTime fechaBorrador;
    private LocalDateTime fechaEmisionReal;
    private LocalDateTime fechaAnulacion;
    private List<ComprobanteVentaDetalleResponse> detalles;
    private List<Long> movimientoStockIds;
    private Long funcionarioId;
    private String funcionarioNombre;
    private Long emitidoPorId;
    private String emitidoPorNombre;
    private Long anuladoPorId;
    private String anuladoPorNombre;
    private String usuarioNombre;
    private String creadoPorNombre;
    private String aprobadoPorNombre;
    private String formaPago;
    private String tipoPago;
    private LocalDate fechaVencimiento;
    private Integer cuotas;
    private Integer frecuenciaDias;
    private String observaciones;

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

    public String getReceptorNombre() {
        return receptorNombre;
    }

    public void setReceptorNombre(String receptorNombre) {
        this.receptorNombre = receptorNombre;
    }

    public String getReceptorNumDoc() {
        return receptorNumDoc;
    }

    public void setReceptorNumDoc(String receptorNumDoc) {
        this.receptorNumDoc = receptorNumDoc;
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

    public String getNotaPedidoNumero() {
        return notaPedidoNumero;
    }

    public void setNotaPedidoNumero(String notaPedidoNumero) {
        this.notaPedidoNumero = notaPedidoNumero;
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

    public SunatEstado getSunatBajaEstado() {
        return sunatBajaEstado;
    }

    public void setSunatBajaEstado(SunatEstado sunatBajaEstado) {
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

    public Long getFuncionarioId() {
        return funcionarioId;
    }

    public void setFuncionarioId(Long funcionarioId) {
        this.funcionarioId = funcionarioId;
    }

    public String getFuncionarioNombre() {
        return funcionarioNombre;
    }

    public void setFuncionarioNombre(String funcionarioNombre) {
        this.funcionarioNombre = funcionarioNombre;
    }

    public Long getEmitidoPorId() {
        return emitidoPorId;
    }

    public void setEmitidoPorId(Long emitidoPorId) {
        this.emitidoPorId = emitidoPorId;
    }

    public String getEmitidoPorNombre() {
        return emitidoPorNombre;
    }

    public void setEmitidoPorNombre(String emitidoPorNombre) {
        this.emitidoPorNombre = emitidoPorNombre;
    }

    public Long getAnuladoPorId() {
        return anuladoPorId;
    }

    public void setAnuladoPorId(Long anuladoPorId) {
        this.anuladoPorId = anuladoPorId;
    }

    public String getAnuladoPorNombre() {
        return anuladoPorNombre;
    }

    public void setAnuladoPorNombre(String anuladoPorNombre) {
        this.anuladoPorNombre = anuladoPorNombre;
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

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
