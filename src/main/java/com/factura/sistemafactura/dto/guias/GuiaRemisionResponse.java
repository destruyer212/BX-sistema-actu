package com.factura.sistemafactura.dto.guias;

import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionMotivoTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GuiaRemisionResponse {
    private Long id;
    private String serie;
    private Integer correlativo;
    private String numero;
    private GuiaRemisionEstado estado;
    private Long clienteId;
    private GuiaRemisionOrigenTipo origenTipo;
    private Long origenId;
    private String direccionPartida;
    private Long departamentoPartidaId;
    private Long provinciaPartidaId;
    private Long distritoPartidaId;
    private String direccionLlegada;
    private Long departamentoLlegadaId;
    private Long provinciaLlegadaId;
    private Long distritoLlegadaId;
    private GuiaRemisionModalidadTraslado modalidadTraslado;
    private Long conductorId;
    private String placaVehiculo;
    private String empresaTransporte;
    private String empresaTransporteRuc;
    private String empresaTransporteDireccion;
    private LocalDate fechaInicioTraslado;
    private BigDecimal pesoBrutoTotal;
    private String unidadMedida;
    private GuiaRemisionMotivoTraslado motivoTraslado;
    private String descripcionMotivo;
    private SunatEstadoGuia sunatEstado;
    private String sunatTicket;
    private String sunatHash;
    private String sunatCdrNombre;
    private String sunatCdrPath;
    private String sunatXmlPath;
    private String sunatZipPath;
    private String sunatMensaje;
    private LocalDateTime sunatFechaEnvio;
    private LocalDateTime sunatFechaRespuesta;
    private GuiaRemisionClienteResponse cliente;
    private List<GuiaRemisionDetalleResponse> detalles = new ArrayList<>();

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

    public GuiaRemisionEstado getEstado() {
        return estado;
    }

    public void setEstado(GuiaRemisionEstado estado) {
        this.estado = estado;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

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

    public String getDireccionPartida() {
        return direccionPartida;
    }

    public void setDireccionPartida(String direccionPartida) {
        this.direccionPartida = direccionPartida;
    }

    public Long getDepartamentoPartidaId() {
        return departamentoPartidaId;
    }

    public void setDepartamentoPartidaId(Long departamentoPartidaId) {
        this.departamentoPartidaId = departamentoPartidaId;
    }

    public Long getProvinciaPartidaId() {
        return provinciaPartidaId;
    }

    public void setProvinciaPartidaId(Long provinciaPartidaId) {
        this.provinciaPartidaId = provinciaPartidaId;
    }

    public Long getDistritoPartidaId() {
        return distritoPartidaId;
    }

    public void setDistritoPartidaId(Long distritoPartidaId) {
        this.distritoPartidaId = distritoPartidaId;
    }

    public String getDireccionLlegada() {
        return direccionLlegada;
    }

    public void setDireccionLlegada(String direccionLlegada) {
        this.direccionLlegada = direccionLlegada;
    }

    public Long getDepartamentoLlegadaId() {
        return departamentoLlegadaId;
    }

    public void setDepartamentoLlegadaId(Long departamentoLlegadaId) {
        this.departamentoLlegadaId = departamentoLlegadaId;
    }

    public Long getProvinciaLlegadaId() {
        return provinciaLlegadaId;
    }

    public void setProvinciaLlegadaId(Long provinciaLlegadaId) {
        this.provinciaLlegadaId = provinciaLlegadaId;
    }

    public Long getDistritoLlegadaId() {
        return distritoLlegadaId;
    }

    public void setDistritoLlegadaId(Long distritoLlegadaId) {
        this.distritoLlegadaId = distritoLlegadaId;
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

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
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

    public SunatEstadoGuia getSunatEstado() {
        return sunatEstado;
    }

    public void setSunatEstado(SunatEstadoGuia sunatEstado) {
        this.sunatEstado = sunatEstado;
    }

    public String getSunatTicket() {
        return sunatTicket;
    }

    public void setSunatTicket(String sunatTicket) {
        this.sunatTicket = sunatTicket;
    }

    public String getSunatHash() {
        return sunatHash;
    }

    public void setSunatHash(String sunatHash) {
        this.sunatHash = sunatHash;
    }

    public String getSunatCdrNombre() {
        return sunatCdrNombre;
    }

    public void setSunatCdrNombre(String sunatCdrNombre) {
        this.sunatCdrNombre = sunatCdrNombre;
    }

    public String getSunatCdrPath() {
        return sunatCdrPath;
    }

    public void setSunatCdrPath(String sunatCdrPath) {
        this.sunatCdrPath = sunatCdrPath;
    }

    public String getSunatXmlPath() {
        return sunatXmlPath;
    }

    public void setSunatXmlPath(String sunatXmlPath) {
        this.sunatXmlPath = sunatXmlPath;
    }

    public String getSunatZipPath() {
        return sunatZipPath;
    }

    public void setSunatZipPath(String sunatZipPath) {
        this.sunatZipPath = sunatZipPath;
    }

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public LocalDateTime getSunatFechaEnvio() {
        return sunatFechaEnvio;
    }

    public void setSunatFechaEnvio(LocalDateTime sunatFechaEnvio) {
        this.sunatFechaEnvio = sunatFechaEnvio;
    }

    public LocalDateTime getSunatFechaRespuesta() {
        return sunatFechaRespuesta;
    }

    public void setSunatFechaRespuesta(LocalDateTime sunatFechaRespuesta) {
        this.sunatFechaRespuesta = sunatFechaRespuesta;
    }

    public GuiaRemisionClienteResponse getCliente() {
        return cliente;
    }

    public void setCliente(GuiaRemisionClienteResponse cliente) {
        this.cliente = cliente;
    }

    public List<GuiaRemisionDetalleResponse> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<GuiaRemisionDetalleResponse> detalles) {
        this.detalles = detalles;
    }
}
