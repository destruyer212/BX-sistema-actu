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
import java.math.BigDecimal;

import com.factura.sistemafactura.entity.enums.TipoPrecioProducto;

@Entity
@Table(name = "comprobante_venta_detalle")
public class ComprobanteVentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comprobante_id", nullable = false)
    private ComprobanteVenta comprobanteVenta;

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

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ComprobanteVenta getComprobanteVenta() {
        return comprobanteVenta;
    }

    public void setComprobanteVenta(ComprobanteVenta comprobanteVenta) {
        this.comprobanteVenta = comprobanteVenta;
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

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
