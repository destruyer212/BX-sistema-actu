package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.converter.TipoPagoComprobanteConverter;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import javax.persistence.CascadeType;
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
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.Convert;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "comprobante_venta")
public class ComprobanteVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoComprobanteVenta tipo;

    @Column(length = 4)
    private String serie;

    @Column
    private Integer correlativo;

    @Column(length = 20)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "almacen_id", nullable = false)
    private Almacen almacen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nota_pedido_id")
    private NotaPedido notaPedido;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoComprobanteVenta estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "sunat_estado", nullable = false, length = 10)
    private SunatEstado sunatEstado;

    @Column(name = "sunat_ticket", length = 50)
    private String sunatTicket;

    @Column(name = "sunat_hash", columnDefinition = "TEXT")
    private String sunatHash;

    @Column(name = "sunat_mensaje", length = 255)
    private String sunatMensaje;

    @Column(name = "sunat_baja_ticket", length = 50)
    private String sunatBajaTicket;

    @Enumerated(EnumType.STRING)
    @Column(name = "sunat_baja_estado", length = 10)
    private SunatEstado sunatBajaEstado;

    @Column(name = "sunat_baja_mensaje", length = 255)
    private String sunatBajaMensaje;

    @Column(name = "sunat_baja_ra_serie", length = 20)
    private String sunatBajaRaSerie;

    @Column(name = "sunat_baja_ra_correlativo", length = 10)
    private String sunatBajaRaCorrelativo;

    @Column(name = "sunat_baja_motivo_codigo", length = 4)
    private String sunatBajaMotivoCodigo;

    @Column(name = "fecha_envio_baja")
    private LocalDateTime fechaEnvioBaja;

    @Column(name = "fecha_respuesta_baja")
    private LocalDateTime fechaRespuestaBaja;

    @Column(name = "fecha_envio_sunat")
    private LocalDateTime fechaEnvioSunat;

    @Column(name = "fecha_respuesta_sunat")
    private LocalDateTime fechaRespuestaSunat;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal igv;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id")
    private Funcionario funcionario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "distrito_id")
    private Distrito distrito;

    @Column(name = "direccion", length = 255)
    private String direccion;

    @Column(name = "fecha_emision")
    private LocalDateTime fechaEmision;

    @Column(name = "fecha_borrador", insertable = false, updatable = false)
    private LocalDateTime fechaBorrador;

    @Column(name = "fecha_emision_real")
    private LocalDateTime fechaEmisionReal;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "emitido_por")
    private Usuario emitidoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulado_por")
    private Usuario anuladoPor;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pago", length = 10)
    private FormaPagoComprobante formaPago;

    @Column(name = "tipo_pago", length = 15)
    @Convert(converter = TipoPagoComprobanteConverter.class)
    private TipoPagoComprobante tipoPago;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    @Column(length = 255)
    private String observaciones;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @Column(name = "motivo_baja", length = 255)
    private String motivoBaja;

    @Column(name = "cuotas")
    private Integer cuotas;

    @Column(name = "frecuencia_dias")
    private Integer frecuenciaDias;

    @Enumerated(EnumType.STRING)
    @Column(name = "ajuste_tipo", length = 12)
    private TipoAjusteNotaPedido ajusteTipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "ajuste_forma", length = 12)
    private FormaAjuste ajusteForma;

    @Column(name = "ajuste_valor", precision = 12, scale = 2)
    private BigDecimal ajusteValor;

    @Column(name = "ajuste_monto", precision = 12, scale = 2)
    private BigDecimal ajusteMonto = BigDecimal.ZERO;

    @Column(name = "receptor_tipo_doc", length = 2)
    private String receptorTipoDoc;

    @Column(name = "receptor_num_doc", length = 15)
    private String receptorNumDoc;

    @Column(name = "receptor_nombre", length = 255)
    private String receptorNombre;

    @OneToMany(mappedBy = "comprobanteVenta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ComprobanteVentaDetalle> detalles = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoComprobanteVenta.BORRADOR;
        }
        if (sunatEstado == null) {
            sunatEstado = SunatEstado.PENDIENTE;
        }
    }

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

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Almacen getAlmacen() {
        return almacen;
    }

    public void setAlmacen(Almacen almacen) {
        this.almacen = almacen;
    }

    public NotaPedido getNotaPedido() {
        return notaPedido;
    }

    public void setNotaPedido(NotaPedido notaPedido) {
        this.notaPedido = notaPedido;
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

    public String getSunatMensaje() {
        return sunatMensaje;
    }

    public void setSunatMensaje(String sunatMensaje) {
        this.sunatMensaje = sunatMensaje;
    }

    public String getSunatBajaTicket() {
        return sunatBajaTicket;
    }

    public void setSunatBajaTicket(String sunatBajaTicket) {
        this.sunatBajaTicket = sunatBajaTicket;
    }

    public SunatEstado getSunatBajaEstado() {
        return sunatBajaEstado;
    }

    public void setSunatBajaEstado(SunatEstado sunatBajaEstado) {
        this.sunatBajaEstado = sunatBajaEstado;
    }

    public String getSunatBajaMensaje() {
        return sunatBajaMensaje;
    }

    public void setSunatBajaMensaje(String sunatBajaMensaje) {
        this.sunatBajaMensaje = sunatBajaMensaje;
    }

    public String getSunatBajaRaSerie() {
        return sunatBajaRaSerie;
    }

    public void setSunatBajaRaSerie(String sunatBajaRaSerie) {
        this.sunatBajaRaSerie = sunatBajaRaSerie;
    }

    public String getSunatBajaRaCorrelativo() {
        return sunatBajaRaCorrelativo;
    }

    public void setSunatBajaRaCorrelativo(String sunatBajaRaCorrelativo) {
        this.sunatBajaRaCorrelativo = sunatBajaRaCorrelativo;
    }

    public String getSunatBajaMotivoCodigo() {
        return sunatBajaMotivoCodigo;
    }

    public void setSunatBajaMotivoCodigo(String sunatBajaMotivoCodigo) {
        this.sunatBajaMotivoCodigo = sunatBajaMotivoCodigo;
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

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Funcionario getFuncionario() {
        return funcionario;
    }

    public void setFuncionario(Funcionario funcionario) {
        this.funcionario = funcionario;
    }

    public Distrito getDistrito() {
        return distrito;
    }

    public void setDistrito(Distrito distrito) {
        this.distrito = distrito;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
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

    public Usuario getEmitidoPor() {
        return emitidoPor;
    }

    public void setEmitidoPor(Usuario emitidoPor) {
        this.emitidoPor = emitidoPor;
    }

    public Usuario getAnuladoPor() {
        return anuladoPor;
    }

    public void setAnuladoPor(Usuario anuladoPor) {
        this.anuladoPor = anuladoPor;
    }

    public FormaPagoComprobante getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(FormaPagoComprobante formaPago) {
        this.formaPago = formaPago;
    }

    public TipoPagoComprobante getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(TipoPagoComprobante tipoPago) {
        this.tipoPago = tipoPago;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public String getMotivoBaja() {
        return motivoBaja;
    }

    public void setMotivoBaja(String motivoBaja) {
        this.motivoBaja = motivoBaja;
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

    public TipoAjusteNotaPedido getAjusteTipo() {
        return ajusteTipo;
    }

    public void setAjusteTipo(TipoAjusteNotaPedido ajusteTipo) {
        this.ajusteTipo = ajusteTipo;
    }

    public FormaAjuste getAjusteForma() {
        return ajusteForma;
    }

    public void setAjusteForma(FormaAjuste ajusteForma) {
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

    public String getReceptorTipoDoc() {
        return receptorTipoDoc;
    }

    public void setReceptorTipoDoc(String receptorTipoDoc) {
        this.receptorTipoDoc = receptorTipoDoc;
    }

    public String getReceptorNumDoc() {
        return receptorNumDoc;
    }

    public void setReceptorNumDoc(String receptorNumDoc) {
        this.receptorNumDoc = receptorNumDoc;
    }

    public String getReceptorNombre() {
        return receptorNombre;
    }

    public void setReceptorNombre(String receptorNombre) {
        this.receptorNombre = receptorNombre;
    }

    public List<ComprobanteVentaDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobanteVentaDetalle> detalles) {
        this.detalles = detalles;
    }
}
