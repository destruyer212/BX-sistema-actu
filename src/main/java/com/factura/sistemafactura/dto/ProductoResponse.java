package com.factura.sistemafactura.dto;

import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.EstadoRegistro;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductoResponse {
    private Long id;
    private String codigoInventario;
    private String nombre;
    private String detalle;
    private String categoriaNombre;
    private Long categoriaId;
    private String estado;
    private BigDecimal precioUnitario;
    private BigDecimal precioCompra;
    private BigDecimal precioMayor;
    private BigDecimal precioPreferencial;
    private Integer stockAlmacen1;
    private Integer stockAlmacen2;
    private Integer stockTotal;
    private LocalDateTime fechaCreacion;
    private String foto;

    public static ProductoResponse from(Producto producto, Integer stock1, Integer stock2) {
        ProductoResponse dto = new ProductoResponse();
        dto.id = producto.getId();
        dto.codigoInventario = producto.getCodigoInventario();
        dto.nombre = producto.getNombre();
        dto.detalle = producto.getDetalle();
        dto.categoriaId = producto.getCategoria() != null ? producto.getCategoria().getId() : null;
        dto.categoriaNombre = producto.getCategoria() != null ? producto.getCategoria().getNombre() : null;
        dto.estado = producto.getEstado() != null ? (producto.getEstado() == EstadoRegistro.ACTIVO ? "Activo" : "Inactivo") : null;
        dto.precioUnitario = producto.getPrecioUnitario();
        dto.precioCompra = producto.getPrecioCompra();
        dto.precioMayor = producto.getPrecioMayor();
        dto.precioPreferencial = producto.getPrecioPreferencial();
        dto.stockAlmacen1 = stock1;
        dto.stockAlmacen2 = stock2;
        int s1 = stock1 != null ? stock1 : 0;
        int s2 = stock2 != null ? stock2 : 0;
        dto.stockTotal = s1 + s2;
        dto.fechaCreacion = producto.getFechaCreacion();
        dto.foto = producto.getFoto();
        return dto;
    }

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

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public void setCategoriaNombre(String categoriaNombre) {
        this.categoriaNombre = categoriaNombre;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public BigDecimal getPrecioMayor() {
        return precioMayor;
    }

    public void setPrecioMayor(BigDecimal precioMayor) {
        this.precioMayor = precioMayor;
    }

    public BigDecimal getPrecioPreferencial() {
        return precioPreferencial;
    }

    public void setPrecioPreferencial(BigDecimal precioPreferencial) {
        this.precioPreferencial = precioPreferencial;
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

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}
