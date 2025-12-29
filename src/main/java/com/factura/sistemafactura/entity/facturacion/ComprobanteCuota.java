package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.enums.CodigoPagoBancoFuente;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteCuota;
import com.factura.sistemafactura.entity.enums.OrigenDeuda;
import com.factura.sistemafactura.entity.personas.Usuario;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "comprobante_cuota",
        uniqueConstraints = @UniqueConstraint(name = "uk_comprobante_cuota",
                columnNames = {"comprobante_id", "nro_cuota"}))
public class ComprobanteCuota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comprobante_id", nullable = false)
    private ComprobanteVenta comprobante;

    @Column(name = "nro_cuota", nullable = false)
    private Integer nroCuota;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private EstadoComprobanteCuota estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen_deuda", nullable = false, length = 10)
    private OrigenDeuda origenDeuda;

    @Column(name = "origen_override", nullable = false)
    private Boolean origenOverride;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen_real", length = 10)
    private OrigenDeuda origenReal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origen_override_usuario_id")
    private Usuario origenOverrideUsuario;

    @Column(name = "origen_override_fecha")
    private LocalDateTime origenOverrideFecha;

    @Column(name = "codigo_pago_banco", length = 60)
    private String codigoPagoBanco;

    @Enumerated(EnumType.STRING)
    @Column(name = "codigo_pago_banco_fuente", length = 30)
    private CodigoPagoBancoFuente codigoPagoBancoFuente;

    @Column(name = "codigo_pago_banco_fecha")
    private LocalDateTime codigoPagoBancoFecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "codigo_pago_banco_usuario_id")
    private Usuario codigoPagoBancoUsuario;

    @Column(name = "monto_pagado", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoPagado;

    @Column(name = "fecha_pago")
    private LocalDate fechaPago;

    @Column(name = "referencia_pago", length = 120)
    private String referenciaPago;

    @Column(name = "observacion", length = 255)
    private String observacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false)
    private Usuario creadoPor;

    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoComprobanteCuota.PENDIENTE;
        }
        if (origenDeuda == null) {
            origenDeuda = OrigenDeuda.LETRAS;
        }
        if (origenOverride == null) {
            origenOverride = Boolean.FALSE;
        }
        if (montoPagado == null) {
            montoPagado = BigDecimal.ZERO;
        }
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ComprobanteVenta getComprobante() {
        return comprobante;
    }

    public void setComprobante(ComprobanteVenta comprobante) {
        this.comprobante = comprobante;
    }

    public Integer getNroCuota() {
        return nroCuota;
    }

    public void setNroCuota(Integer nroCuota) {
        this.nroCuota = nroCuota;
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

    public EstadoComprobanteCuota getEstado() {
        return estado;
    }

    public void setEstado(EstadoComprobanteCuota estado) {
        this.estado = estado;
    }

    public OrigenDeuda getOrigenDeuda() {
        return origenDeuda;
    }

    public void setOrigenDeuda(OrigenDeuda origenDeuda) {
        this.origenDeuda = origenDeuda;
    }

    public Boolean getOrigenOverride() {
        return origenOverride;
    }

    public void setOrigenOverride(Boolean origenOverride) {
        this.origenOverride = origenOverride;
    }

    public OrigenDeuda getOrigenReal() {
        return origenReal;
    }

    public void setOrigenReal(OrigenDeuda origenReal) {
        this.origenReal = origenReal;
    }

    public Usuario getOrigenOverrideUsuario() {
        return origenOverrideUsuario;
    }

    public void setOrigenOverrideUsuario(Usuario origenOverrideUsuario) {
        this.origenOverrideUsuario = origenOverrideUsuario;
    }

    public LocalDateTime getOrigenOverrideFecha() {
        return origenOverrideFecha;
    }

    public void setOrigenOverrideFecha(LocalDateTime origenOverrideFecha) {
        this.origenOverrideFecha = origenOverrideFecha;
    }

    public String getCodigoPagoBanco() {
        return codigoPagoBanco;
    }

    public void setCodigoPagoBanco(String codigoPagoBanco) {
        this.codigoPagoBanco = codigoPagoBanco;
    }

    public CodigoPagoBancoFuente getCodigoPagoBancoFuente() {
        return codigoPagoBancoFuente;
    }

    public void setCodigoPagoBancoFuente(CodigoPagoBancoFuente codigoPagoBancoFuente) {
        this.codigoPagoBancoFuente = codigoPagoBancoFuente;
    }

    public LocalDateTime getCodigoPagoBancoFecha() {
        return codigoPagoBancoFecha;
    }

    public void setCodigoPagoBancoFecha(LocalDateTime codigoPagoBancoFecha) {
        this.codigoPagoBancoFecha = codigoPagoBancoFecha;
    }

    public Usuario getCodigoPagoBancoUsuario() {
        return codigoPagoBancoUsuario;
    }

    public void setCodigoPagoBancoUsuario(Usuario codigoPagoBancoUsuario) {
        this.codigoPagoBancoUsuario = codigoPagoBancoUsuario;
    }

    public BigDecimal getMontoPagado() {
        return montoPagado;
    }

    public void setMontoPagado(BigDecimal montoPagado) {
        this.montoPagado = montoPagado;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getReferenciaPago() {
        return referenciaPago;
    }

    public void setReferenciaPago(String referenciaPago) {
        this.referenciaPago = referenciaPago;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
