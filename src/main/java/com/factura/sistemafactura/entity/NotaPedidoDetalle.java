package com.factura.sistemafactura.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.OneToMany;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "nota_pedido_detalle")
public class NotaPedidoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nota_pedido_id", nullable = false)
    private NotaPedido notaPedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Enumerated(EnumType.STRING)
    @Column(name = "descuento_tipo", length = 12)
    private DescuentoTipo descuentoTipo;

    @Column(name = "descuento_valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal descuentoValor = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "incremento_tipo", length = 12)
    private DescuentoTipo incrementoTipo;

    @Column(name = "incremento_valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal incrementoValor = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @OneToMany(mappedBy = "detalle", orphanRemoval = true, cascade = javax.persistence.CascadeType.ALL)
    private List<NotaPedidoDetalleAlmacen> retirosPorAlmacen = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public NotaPedido getNotaPedido() {
        return notaPedido;
    }

    public void setNotaPedido(NotaPedido notaPedido) {
        this.notaPedido = notaPedido;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public DescuentoTipo getDescuentoTipo() {
        return descuentoTipo;
    }

    public void setDescuentoTipo(DescuentoTipo descuentoTipo) {
        this.descuentoTipo = descuentoTipo;
    }

    public BigDecimal getDescuentoValor() {
        return descuentoValor;
    }

    public void setDescuentoValor(BigDecimal descuentoValor) {
        this.descuentoValor = descuentoValor;
    }

    public DescuentoTipo getIncrementoTipo() {
        return incrementoTipo;
    }

    public void setIncrementoTipo(DescuentoTipo incrementoTipo) {
        this.incrementoTipo = incrementoTipo;
    }

    public BigDecimal getIncrementoValor() {
        return incrementoValor;
    }

    public void setIncrementoValor(BigDecimal incrementoValor) {
        this.incrementoValor = incrementoValor;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public List<NotaPedidoDetalleAlmacen> getRetirosPorAlmacen() {
        return retirosPorAlmacen;
    }

    public void setRetirosPorAlmacen(List<NotaPedidoDetalleAlmacen> retirosPorAlmacen) {
        this.retirosPorAlmacen = retirosPorAlmacen;
    }
}
