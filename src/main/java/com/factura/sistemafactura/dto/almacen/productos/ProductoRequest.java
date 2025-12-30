package com.factura.sistemafactura.dto.almacen.productos;

import com.factura.sistemafactura.entity.enums.TipoIgv;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PositiveOrZero;

public class ProductoRequest {
    @NotBlank
    private String codigoInventario;
    @NotBlank
    private String nombre;
    private String detalle;
    @NotNull
    private Long categoriaId;
    private Long modeloId;
    private Double precioUnitario;
    private Double precioCompra;
    private Double precioMayor;
    private Double precioPreferencial;
    private Double precioOferta;
    private Double precioR;
    @PositiveOrZero
    private Integer stockAlmacen1;
    @PositiveOrZero
    private Integer stockAlmacen2;
    @PositiveOrZero
    private Integer stockAlmacen3;
    private String foto;
    private TipoIgv tipoIgv;
    private Boolean afectoIgv;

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

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public Long getModeloId() {
        return modeloId;
    }

    public void setModeloId(Long modeloId) {
        this.modeloId = modeloId;
    }

    public Double getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(Double precioUnitario) {
        this.precioUnitario = precioUnitario;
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

    public Double getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(Double precioCompra) {
        this.precioCompra = precioCompra;
    }

    public Double getPrecioMayor() {
        return precioMayor;
    }

    public void setPrecioMayor(Double precioMayor) {
        this.precioMayor = precioMayor;
    }

    public Double getPrecioPreferencial() {
        return precioPreferencial;
    }

    public void setPrecioPreferencial(Double precioPreferencial) {
        this.precioPreferencial = precioPreferencial;
    }

    public Double getPrecioOferta() {
        return precioOferta;
    }

    public void setPrecioOferta(Double precioOferta) {
        this.precioOferta = precioOferta;
    }

    public Double getPrecioR() {
        return precioR;
    }

    public void setPrecioR(Double precioR) {
        this.precioR = precioR;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public TipoIgv getTipoIgv() {
        return tipoIgv;
    }

    public void setTipoIgv(TipoIgv tipoIgv) {
        this.tipoIgv = tipoIgv;
    }

    public Boolean getAfectoIgv() {
        return afectoIgv;
    }

    public void setAfectoIgv(Boolean afectoIgv) {
        this.afectoIgv = afectoIgv;
    }
}
