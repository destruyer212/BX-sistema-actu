package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.almacen.Producto;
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

import com.factura.sistemafactura.entity.enums.FormaAjuste;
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

    @Column(name = "precio_unitario_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitarioFinal = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "precio_tipo", nullable = false, length = 15)
    private TipoPrecioProducto precioTipo = TipoPrecioProducto.UNITARIO;

    @Column(name = "precio_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioBase;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "subtotal_item", precision = 12, scale = 2)
    private BigDecimal subtotalItem;

    @Column(name = "igv_item", precision = 12, scale = 2)
    private BigDecimal igvItem;

    @Column(name = "total_item", precision = 12, scale = 2)
    private BigDecimal totalItem;

    @Column(name = "igv_porcentaje", precision = 5, scale = 2)
    private BigDecimal igvPorcentaje;

    @Column(name = "precio_incluye_igv")
    private Boolean precioIncluyeIgv;

    @Enumerated(EnumType.STRING)
    @Column(name = "descuento_tipo", length = 12)
    private FormaAjuste descuentoTipo;

    @Column(name = "descuento_valor", precision = 12, scale = 2)
    private BigDecimal descuentoValor = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "incremento_tipo", length = 12)
    private FormaAjuste incrementoTipo;

    @Column(name = "incremento_valor", precision = 12, scale = 2)
    private BigDecimal incrementoValor = BigDecimal.ZERO;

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

    public BigDecimal getPrecioUnitarioFinal() {
        return precioUnitarioFinal;
    }

    public void setPrecioUnitarioFinal(BigDecimal precioUnitarioFinal) {
        this.precioUnitarioFinal = precioUnitarioFinal;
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

    public BigDecimal getSubtotalItem() {
        return subtotalItem;
    }

    public void setSubtotalItem(BigDecimal subtotalItem) {
        this.subtotalItem = subtotalItem;
    }

    public BigDecimal getIgvItem() {
        return igvItem;
    }

    public void setIgvItem(BigDecimal igvItem) {
        this.igvItem = igvItem;
    }

    public BigDecimal getTotalItem() {
        return totalItem;
    }

    public void setTotalItem(BigDecimal totalItem) {
        this.totalItem = totalItem;
    }

    public BigDecimal getIgvPorcentaje() {
        return igvPorcentaje;
    }

    public void setIgvPorcentaje(BigDecimal igvPorcentaje) {
        this.igvPorcentaje = igvPorcentaje;
    }

    public Boolean getPrecioIncluyeIgv() {
        return precioIncluyeIgv;
    }

    public void setPrecioIncluyeIgv(Boolean precioIncluyeIgv) {
        this.precioIncluyeIgv = precioIncluyeIgv;
    }

    public FormaAjuste getDescuentoTipo() {
        return descuentoTipo;
    }

    public void setDescuentoTipo(FormaAjuste descuentoTipo) {
        this.descuentoTipo = descuentoTipo;
    }

    public BigDecimal getDescuentoValor() {
        return descuentoValor;
    }

    public void setDescuentoValor(BigDecimal descuentoValor) {
        this.descuentoValor = descuentoValor != null ? descuentoValor : BigDecimal.ZERO;
    }

    public FormaAjuste getIncrementoTipo() {
        return incrementoTipo;
    }

    public void setIncrementoTipo(FormaAjuste incrementoTipo) {
        this.incrementoTipo = incrementoTipo;
    }

    public BigDecimal getIncrementoValor() {
        return incrementoValor;
    }

    public void setIncrementoValor(BigDecimal incrementoValor) {
        this.incrementoValor = incrementoValor != null ? incrementoValor : BigDecimal.ZERO;
    }

    public List<NotaPedidoDetalleAlmacen> getRetirosPorAlmacen() {
        return retirosPorAlmacen;
    }

    public void setRetirosPorAlmacen(List<NotaPedidoDetalleAlmacen> retirosPorAlmacen) {
        this.retirosPorAlmacen = retirosPorAlmacen;
    }
}
