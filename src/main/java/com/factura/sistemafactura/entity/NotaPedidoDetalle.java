package com.factura.sistemafactura.entity;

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
import javax.persistence.Table;
import javax.persistence.OneToMany;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.factura.sistemafactura.entity.enums.TipoPrecioProducto;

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
    @Column(name = "precio_tipo", nullable = false, length = 15)
    private TipoPrecioProducto precioTipo = TipoPrecioProducto.UNITARIO;

    @Column(name = "precio_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioBase;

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

    public TipoPrecioProducto getPrecioTipo() {
        return precioTipo;
    }

    public void setPrecioTipo(TipoPrecioProducto precioTipo) {
        this.precioTipo = precioTipo;
    }

    public BigDecimal getPrecioBase() {
        return precioBase;
    }

    public void setPrecioBase(BigDecimal precioBase) {
        this.precioBase = precioBase;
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
