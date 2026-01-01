package com.factura.sistemafactura.entity.guias;

import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionMotivoTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.ubigeo.Departamento;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.entity.ubigeo.Provincia;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.ForeignKey;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "guia_remision",
        uniqueConstraints = @UniqueConstraint(name = "uk_guia_serie_correlativo", columnNames = {"serie", "correlativo"}))
public class GuiaRemision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 10)
    private String serie;

    @Column
    private Integer correlativo;

    @Column(length = 20)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_cliente"))
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen_tipo", nullable = false, length = 20)
    private GuiaRemisionOrigenTipo origenTipo;

    @Column(name = "origen_id", nullable = false)
    private Long origenId;

    @Column(name = "direccion_partida", nullable = false, length = 255)
    private String direccionPartida;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departamento_partida_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_departamento_partida"))
    private Departamento departamentoPartida;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provincia_partida_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_provincia_partida"))
    private Provincia provinciaPartida;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "distrito_partida_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_distrito_partida"))
    private Distrito distritoPartida;

    @Column(name = "direccion_llegada", nullable = false, length = 255)
    private String direccionLlegada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departamento_llegada_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_departamento_llegada"))
    private Departamento departamentoLlegada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provincia_llegada_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_provincia_llegada"))
    private Provincia provinciaLlegada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "distrito_llegada_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_distrito_llegada"))
    private Distrito distritoLlegada;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_traslado", nullable = false, length = 10)
    private GuiaRemisionModalidadTraslado modalidadTraslado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conductor_id", foreignKey = @ForeignKey(name = "fk_guia_conductor"))
    private Conductor conductor;

    @Column(name = "placa_vehiculo", length = 10)
    private String placaVehiculo;

    @Column(name = "empresa_transporte", length = 150)
    private String empresaTransporte;

    @Column(name = "empresa_transporte_ruc", length = 11)
    private String empresaTransporteRuc;

    @Column(name = "empresa_transporte_direccion", length = 255)
    private String empresaTransporteDireccion;

    @Column(name = "fecha_inicio_traslado", nullable = false)
    private LocalDate fechaInicioTraslado;

    @Column(name = "peso_bruto_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoBrutoTotal;

    @Column(name = "unidad_medida", nullable = false, length = 5)
    private String unidadMedida;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_traslado", nullable = false, length = 15)
    private GuiaRemisionMotivoTraslado motivoTraslado;

    @Column(name = "descripcion_motivo", length = 255)
    private String descripcionMotivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private GuiaRemisionEstado estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "sunat_estado", length = 20)
    private SunatEstadoGuia sunatEstado;

    @Column(name = "sunat_ticket", length = 50)
    private String sunatTicket;

    @Column(name = "sunat_hash", columnDefinition = "TEXT")
    private String sunatHash;

    @Column(name = "sunat_cdr_nombre", length = 255)
    private String sunatCdrNombre;

    @Column(name = "sunat_cdr_path", length = 512)
    private String sunatCdrPath;

    @Column(name = "sunat_xml_path", length = 512)
    private String sunatXmlPath;

    @Column(name = "sunat_zip_path", length = 512)
    private String sunatZipPath;

    @Column(name = "sunat_mensaje", length = 255)
    private String sunatMensaje;

    @Column(name = "sunat_fecha_envio")
    private LocalDateTime sunatFechaEnvio;

    @Column(name = "sunat_fecha_respuesta")
    private LocalDateTime sunatFechaRespuesta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false,
            foreignKey = @ForeignKey(name = "fk_guia_creado_por"))
    private Usuario creadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id", foreignKey = @ForeignKey(name = "fk_guia_funcionario"))
    private Funcionario funcionario;

    @Column(name = "creado_en", updatable = false)
    private LocalDateTime creadoEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actualizado_por", foreignKey = @ForeignKey(name = "fk_guia_actualizado_por"))
    private Usuario actualizadoPor;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulado_por", foreignKey = @ForeignKey(name = "fk_guia_anulado_por"))
    private Usuario anuladoPor;

    @Column(name = "anulado_en")
    private LocalDateTime anuladoEn;

    @OneToMany(mappedBy = "guiaRemision", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GuiaRemisionDetalle> detalles = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = GuiaRemisionEstado.REGISTRADA;
        }
        if (sunatEstado == null) {
            sunatEstado = SunatEstadoGuia.PENDIENTE;
        }
        if (unidadMedida == null) {
            unidadMedida = "KGM";
        }
        if (creadoEn == null) {
            creadoEn = LocalDateTime.now();
        }
        if (actualizadoEn == null) {
            actualizadoEn = creadoEn;
        }
    }

    @PreUpdate
    public void preUpdate() {
        actualizadoEn = LocalDateTime.now();
    }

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

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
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

    public Funcionario getFuncionario() {
        return funcionario;
    }

    public void setFuncionario(Funcionario funcionario) {
        this.funcionario = funcionario;
    }

    public String getDireccionPartida() {
        return direccionPartida;
    }

    public void setDireccionPartida(String direccionPartida) {
        this.direccionPartida = direccionPartida;
    }

    public Departamento getDepartamentoPartida() {
        return departamentoPartida;
    }

    public void setDepartamentoPartida(Departamento departamentoPartida) {
        this.departamentoPartida = departamentoPartida;
    }

    public Provincia getProvinciaPartida() {
        return provinciaPartida;
    }

    public void setProvinciaPartida(Provincia provinciaPartida) {
        this.provinciaPartida = provinciaPartida;
    }

    public Distrito getDistritoPartida() {
        return distritoPartida;
    }

    public void setDistritoPartida(Distrito distritoPartida) {
        this.distritoPartida = distritoPartida;
    }

    public String getDireccionLlegada() {
        return direccionLlegada;
    }

    public void setDireccionLlegada(String direccionLlegada) {
        this.direccionLlegada = direccionLlegada;
    }

    public Departamento getDepartamentoLlegada() {
        return departamentoLlegada;
    }

    public void setDepartamentoLlegada(Departamento departamentoLlegada) {
        this.departamentoLlegada = departamentoLlegada;
    }

    public Provincia getProvinciaLlegada() {
        return provinciaLlegada;
    }

    public void setProvinciaLlegada(Provincia provinciaLlegada) {
        this.provinciaLlegada = provinciaLlegada;
    }

    public Distrito getDistritoLlegada() {
        return distritoLlegada;
    }

    public void setDistritoLlegada(Distrito distritoLlegada) {
        this.distritoLlegada = distritoLlegada;
    }

    public GuiaRemisionModalidadTraslado getModalidadTraslado() {
        return modalidadTraslado;
    }

    public void setModalidadTraslado(GuiaRemisionModalidadTraslado modalidadTraslado) {
        this.modalidadTraslado = modalidadTraslado;
    }

    public Conductor getConductor() {
        return conductor;
    }

    public void setConductor(Conductor conductor) {
        this.conductor = conductor;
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

    public GuiaRemisionEstado getEstado() {
        return estado;
    }

    public void setEstado(GuiaRemisionEstado estado) {
        this.estado = estado;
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

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public Usuario getActualizadoPor() {
        return actualizadoPor;
    }

    public void setActualizadoPor(Usuario actualizadoPor) {
        this.actualizadoPor = actualizadoPor;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    public Usuario getAnuladoPor() {
        return anuladoPor;
    }

    public void setAnuladoPor(Usuario anuladoPor) {
        this.anuladoPor = anuladoPor;
    }

    public LocalDateTime getAnuladoEn() {
        return anuladoEn;
    }

    public void setAnuladoEn(LocalDateTime anuladoEn) {
        this.anuladoEn = anuladoEn;
    }

    public List<GuiaRemisionDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<GuiaRemisionDetalle> detalles) {
        this.detalles = detalles;
    }
}
