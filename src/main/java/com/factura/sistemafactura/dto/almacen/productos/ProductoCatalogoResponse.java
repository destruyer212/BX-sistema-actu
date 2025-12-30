package com.factura.sistemafactura.dto.almacen.productos;

import com.factura.sistemafactura.dto.almacen.stock.StockPorAlmacenResponse;
import java.math.BigDecimal;
import java.util.List;

public class ProductoCatalogoResponse {
    private Long id;
    private String codigoInventario;
    private String nombre;
    private BigDecimal precioMayor;
    private BigDecimal precioUnitario;
    private BigDecimal precioOferta;
    private BigDecimal precioPreferencial;
    private BigDecimal precioR;
    private List<StockPorAlmacenResponse> stockPorAlmacen;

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

    public BigDecimal getPrecioMayor() {
        return precioMayor;
    }

    public void setPrecioMayor(BigDecimal precioMayor) {
        this.precioMayor = precioMayor;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public BigDecimal getPrecioOferta() {
        return precioOferta;
    }

    public void setPrecioOferta(BigDecimal precioOferta) {
        this.precioOferta = precioOferta;
    }

    public BigDecimal getPrecioPreferencial() {
        return precioPreferencial;
    }

    public void setPrecioPreferencial(BigDecimal precioPreferencial) {
        this.precioPreferencial = precioPreferencial;
    }

    public BigDecimal getPrecioR() {
        return precioR;
    }

    public void setPrecioR(BigDecimal precioR) {
        this.precioR = precioR;
    }

    public List<StockPorAlmacenResponse> getStockPorAlmacen() {
        return stockPorAlmacen;
    }

    public void setStockPorAlmacen(List<StockPorAlmacenResponse> stockPorAlmacen) {
        this.stockPorAlmacen = stockPorAlmacen;
    }
}
