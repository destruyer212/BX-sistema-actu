package com.factura.sistemafactura.dto.guias;

import com.factura.sistemafactura.entity.enums.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionMotivoTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class GuiaRemisionCreateRequest {
    private GuiaRemisionOrigenTipo origenTipo;
    private Long origenId;
    private GuiaRemisionModalidadTraslado modalidadTraslado;
    private Long conductorId;
    private String placaVehiculo;
    private String empresaTransporte;
    private String empresaTransporteRuc;
    private String empresaTransporteDireccion;
    private LocalDate fechaInicioTraslado;
    private BigDecimal pesoBrutoTotal;
    private GuiaRemisionMotivoTraslado motivoTraslado;
    private String descripcionMotivo;

    public GuiaRemisionOrigenTipo getOrigenTipo() {
        return origenTipo;
    }

    public void setOrigenTipo(GuiaRemisionOrigenTipo origenTipo) {
        this.origenTipo = origenTipo;
    }

    public Long getOrigenId() {
        return origenId;
    }

    public void setOrigenId(Long origenId) {
        this.origenId = origenId;
    }

    public GuiaRemisionModalidadTraslado getModalidadTraslado() {
        return modalidadTraslado;
    }

    public void setModalidadTraslado(GuiaRemisionModalidadTraslado modalidadTraslado) {
        this.modalidadTraslado = modalidadTraslado;
    }

    public Long getConductorId() {
        return conductorId;
    }

    public void setConductorId(Long conductorId) {
        this.conductorId = conductorId;
    }

    public String getPlacaVehiculo() {
        return placaVehiculo;
    }

    public void setPlacaVehiculo(String placaVehiculo) {
        this.placaVehiculo = placaVehiculo;
    }

    public String getEmpresaTransporte() {
        return empresaTransporte;
    }

    public void setEmpresaTransporte(String empresaTransporte) {
        this.empresaTransporte = empresaTransporte;
    }

    public String getEmpresaTransporteRuc() {
        return empresaTransporteRuc;
    }

    public void setEmpresaTransporteRuc(String empresaTransporteRuc) {
        this.empresaTransporteRuc = empresaTransporteRuc;
    }

    public String getEmpresaTransporteDireccion() {
        return empresaTransporteDireccion;
    }

    public void setEmpresaTransporteDireccion(String empresaTransporteDireccion) {
        this.empresaTransporteDireccion = empresaTransporteDireccion;
    }

    public LocalDate getFechaInicioTraslado() {
        return fechaInicioTraslado;
    }

    public void setFechaInicioTraslado(LocalDate fechaInicioTraslado) {
        this.fechaInicioTraslado = fechaInicioTraslado;
    }

    public BigDecimal getPesoBrutoTotal() {
        return pesoBrutoTotal;
    }

    public void setPesoBrutoTotal(BigDecimal pesoBrutoTotal) {
        this.pesoBrutoTotal = pesoBrutoTotal;
    }

    public GuiaRemisionMotivoTraslado getMotivoTraslado() {
        return motivoTraslado;
    }

    public void setMotivoTraslado(GuiaRemisionMotivoTraslado motivoTraslado) {
        this.motivoTraslado = motivoTraslado;
    }

    public String getDescripcionMotivo() {
        return descripcionMotivo;
    }

    public void setDescripcionMotivo(String descripcionMotivo) {
        this.descripcionMotivo = descripcionMotivo;
    }
}
