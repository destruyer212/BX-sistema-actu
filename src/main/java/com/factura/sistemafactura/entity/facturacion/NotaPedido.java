package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;
import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "nota_pedido")
public class NotaPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 4)
    private String serie;

    @Column
    private Integer correlativo;

    @Column(length = 20, insertable = false, updatable = false)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "distrito_id")
    private Distrito distrito;

    @Column(name = "direccion", length = 255)
    private String direccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoNotaPedido estado;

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
    private Funcionario vendedor;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", insertable = false, updatable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "fecha_aprobacion")
    private LocalDateTime fechaAprobacion;

    @Column(name = "fecha_cancelacion")
    private LocalDateTime fechaCancelacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelado_por")
    private Usuario canceladoPor;

    @Column(name = "motivo_cancelacion", length = 255)
    private String motivoCancelacion;

    @Column(name = "venta_confirmada", nullable = false)
    private boolean ventaConfirmada;

    @Column(name = "fecha_venta_confirmada")
    private LocalDateTime fechaVentaConfirmada;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_confirmada_por")
    private Usuario ventaConfirmadaPor;

    @Column(name = "motivo_venta_confirmada", length = 255)
    private String motivoVentaConfirmada;

    @Enumerated(EnumType.STRING)
    @Column(name = "ajuste_tipo", length = 12)
    private TipoAjusteNotaPedido ajusteTipo; // DESCUENTO o INCREMENTO

    @Enumerated(EnumType.STRING)
    @Column(name = "ajuste_forma", length = 12)
    private FormaAjuste ajusteForma; // MONTO o PORCENTAJE

    @Column(name = "ajuste_valor", precision = 12, scale = 2)
    private BigDecimal ajusteValor;

    @Column(name = "ajuste_monto", precision = 12, scale = 2, nullable = false)
    private BigDecimal ajusteMonto = BigDecimal.ZERO;

    @OneToMany(mappedBy = "notaPedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotaPedidoDetalle> detalles = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoNotaPedido.PENDIENTE;
        }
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

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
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

    public EstadoNotaPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoNotaPedido estado) {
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

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Funcionario getVendedor() {
        return vendedor;
    }

    public void setVendedor(Funcionario vendedor) {
        this.vendedor = vendedor;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public LocalDateTime getFechaAprobacion() {
        return fechaAprobacion;
    }

    public void setFechaAprobacion(LocalDateTime fechaAprobacion) {
        this.fechaAprobacion = fechaAprobacion;
    }

    public LocalDateTime getFechaCancelacion() {
        return fechaCancelacion;
    }

    public void setFechaCancelacion(LocalDateTime fechaCancelacion) {
        this.fechaCancelacion = fechaCancelacion;
    }

    public Usuario getCanceladoPor() {
        return canceladoPor;
    }

    public void setCanceladoPor(Usuario canceladoPor) {
        this.canceladoPor = canceladoPor;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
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

    public Usuario getVentaConfirmadaPor() {
        return ventaConfirmadaPor;
    }

    public void setVentaConfirmadaPor(Usuario ventaConfirmadaPor) {
        this.ventaConfirmadaPor = ventaConfirmadaPor;
    }

    public String getMotivoVentaConfirmada() {
        return motivoVentaConfirmada;
    }

    public void setMotivoVentaConfirmada(String motivoVentaConfirmada) {
        this.motivoVentaConfirmada = motivoVentaConfirmada;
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

    public List<NotaPedidoDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaPedidoDetalle> detalles) {
        this.detalles = detalles;
    }
}
