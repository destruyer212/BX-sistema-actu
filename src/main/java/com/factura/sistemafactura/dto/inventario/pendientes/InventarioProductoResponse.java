package com.factura.sistemafactura.dto.inventario.pendientes;

import java.time.LocalDateTime;

public class InventarioProductoResponse {
    private Long id;
    private String codigoInventario;
    private String nombre;
    private String categoria;
    private String estado;
    private Integer stockAlmacen1;
    private Integer stockAlmacen2;
    private Integer stockAlmacen3;
    private Integer stockTotal;
    private LocalDateTime fechaCreacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Integer getStockAlmacen1() {
        return stockAlmacen1;
    }

    public void setStockAlmacen1(Integer stockAlmacen1) {
        this.stockAlmacen1 = stockAlmacen1;
    }

    public Integer getStockAlmacen2() {
        return stockAlmacen2;
    }

    public void setStockAlmacen2(Integer stockAlmacen2) {
        this.stockAlmacen2 = stockAlmacen2;
    }

    public Integer getStockAlmacen3() {
        return stockAlmacen3;
    }

    public void setStockAlmacen3(Integer stockAlmacen3) {
        this.stockAlmacen3 = stockAlmacen3;
    }

    public Integer getStockTotal() {
        return stockTotal;
    }

    public void setStockTotal(Integer stockTotal) {
        this.stockTotal = stockTotal;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
