package com.factura.sistemafactura.dto.almacen.compra;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductoCompraResumenResponse {

    private Long productoId;
    private String codigoInventario;
    private String nombre;
    private Long cantidadTotal;
    private BigDecimal ultimoCosto;
    private Long ultimoProveedorId;
    private String ultimoProveedorNombre;
    private LocalDateTime fechaUltimaCompra;
    private String estadoHistorial;

    public ProductoCompraResumenResponse() {
    }

    public ProductoCompraResumenResponse(Long productoId, String codigoInventario, String nombre, Long cantidadTotal) {
        this.productoId = productoId;
        this.codigoInventario = codigoInventario;
        this.nombre = nombre;
        this.cantidadTotal = cantidadTotal;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Long getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Long cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public BigDecimal getUltimoCosto() {
        return ultimoCosto;
    }

    public void setUltimoCosto(BigDecimal ultimoCosto) {
        this.ultimoCosto = ultimoCosto;
    }

    public Long getUltimoProveedorId() {
        return ultimoProveedorId;
    }

    public void setUltimoProveedorId(Long ultimoProveedorId) {
        this.ultimoProveedorId = ultimoProveedorId;
    }

    public String getUltimoProveedorNombre() {
        return ultimoProveedorNombre;
    }

    public void setUltimoProveedorNombre(String ultimoProveedorNombre) {
        this.ultimoProveedorNombre = ultimoProveedorNombre;
    }

    public LocalDateTime getFechaUltimaCompra() {
        return fechaUltimaCompra;
    }

    public void setFechaUltimaCompra(LocalDateTime fechaUltimaCompra) {
        this.fechaUltimaCompra = fechaUltimaCompra;
    }

    public String getEstadoHistorial() {
        return estadoHistorial;
    }

    public void setEstadoHistorial(String estadoHistorial) {
        this.estadoHistorial = estadoHistorial;
    }
}
