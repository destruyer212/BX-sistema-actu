package com.factura.sistemafactura.integrations.nubefact.dto;

import java.math.BigDecimal;

/**
 * DTO de item para el detalle del comprobante.
 */
public class NubefactItemRequest {

    private String unidad_de_medida; // NIU/ZZ
    private String codigo; // codigo interno
    private String codigo_producto_sunat = ""; // catalogo SUNAT
    private String descripcion; // detalle del item
    private Integer cantidad; // cantidad
    private BigDecimal valor_unitario; // sin IGV
    private BigDecimal precio_unitario; // con IGV
    private String descuento = ""; // descuento opcional
    private BigDecimal subtotal; // base sin IGV
    private Integer tipo_de_igv; // codigo IGV
    private BigDecimal igv; // IGV del item
    private BigDecimal total; // total del item
    private Boolean anticipo_regularizacion = false; // anticipo flag
    private String anticipo_documento_serie = ""; // serie anticipo
    private String anticipo_documento_numero = ""; // numero anticipo

    // Devuelve la unidad de medida del item.
    public String getUnidad_de_medida() {
        return unidad_de_medida;
    }

    // Asigna la unidad de medida del item.
    public void setUnidad_de_medida(String unidad_de_medida) {
        this.unidad_de_medida = unidad_de_medida;
    }

    // Devuelve el codigo interno del item.
    public String getCodigo() {
        return codigo;
    }

    // Asigna el codigo interno del item.
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    // Devuelve el codigo SUNAT del producto.
    public String getCodigo_producto_sunat() {
        return codigo_producto_sunat;
    }

    // Asigna el codigo SUNAT del producto.
    public void setCodigo_producto_sunat(String codigo_producto_sunat) {
        this.codigo_producto_sunat = codigo_producto_sunat;
    }

    // Devuelve la descripcion del item.
    public String getDescripcion() {
        return descripcion;
    }

    // Asigna la descripcion del item.
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    // Devuelve la cantidad del item.
    public Integer getCantidad() {
        return cantidad;
    }

    // Asigna la cantidad del item.
    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    // Devuelve el valor unitario sin IGV.
    public BigDecimal getValor_unitario() {
        return valor_unitario;
    }

    // Asigna el valor unitario sin IGV.
    public void setValor_unitario(BigDecimal valor_unitario) {
        this.valor_unitario = valor_unitario;
    }

    // Devuelve el precio unitario con IGV.
    public BigDecimal getPrecio_unitario() {
        return precio_unitario;
    }

    // Asigna el precio unitario con IGV.
    public void setPrecio_unitario(BigDecimal precio_unitario) {
        this.precio_unitario = precio_unitario;
    }

    // Devuelve el descuento del item.
    public String getDescuento() {
        return descuento;
    }

    // Asigna el descuento del item.
    public void setDescuento(String descuento) {
        this.descuento = descuento;
    }

    // Devuelve el subtotal sin IGV.
    public BigDecimal getSubtotal() {
        return subtotal;
    }

    // Asigna el subtotal sin IGV.
    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    // Devuelve el tipo de IGV del item.
    public Integer getTipo_de_igv() {
        return tipo_de_igv;
    }

    // Asigna el tipo de IGV del item.
    public void setTipo_de_igv(Integer tipo_de_igv) {
        this.tipo_de_igv = tipo_de_igv;
    }

    // Devuelve el IGV del item.
    public BigDecimal getIgv() {
        return igv;
    }

    // Asigna el IGV del item.
    public void setIgv(BigDecimal igv) {
        this.igv = igv;
    }

    // Devuelve el total del item.
    public BigDecimal getTotal() {
        return total;
    }

    // Asigna el total del item.
    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    // Devuelve si el item regulariza un anticipo.
    public Boolean getAnticipo_regularizacion() {
        return anticipo_regularizacion;
    }

    // Asigna si el item regulariza un anticipo.
    public void setAnticipo_regularizacion(Boolean anticipo_regularizacion) {
        this.anticipo_regularizacion = anticipo_regularizacion;
    }

    // Devuelve la serie del documento de anticipo.
    public String getAnticipo_documento_serie() {
        return anticipo_documento_serie;
    }

    // Asigna la serie del documento de anticipo.
    public void setAnticipo_documento_serie(String anticipo_documento_serie) {
        this.anticipo_documento_serie = anticipo_documento_serie;
    }

    // Devuelve el numero del documento de anticipo.
    public String getAnticipo_documento_numero() {
        return anticipo_documento_numero;
    }

    // Asigna el numero del documento de anticipo.
    public void setAnticipo_documento_numero(String anticipo_documento_numero) {
        this.anticipo_documento_numero = anticipo_documento_numero;
    }
}
