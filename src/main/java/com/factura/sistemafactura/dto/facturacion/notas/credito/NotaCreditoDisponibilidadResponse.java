package com.factura.sistemafactura.dto.facturacion.notas.credito;

import java.math.BigDecimal;

public class NotaCreditoDisponibilidadResponse {

    private Long productoId;
    private Integer vendido;
    private Integer devueltoAceptado;
    private Integer disponible;
    private BigDecimal precioUnitarioOriginal;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Integer getVendido() {
        return vendido;
    }

    public void setVendido(Integer vendido) {
        this.vendido = vendido;
    }

    public Integer getDevueltoAceptado() {
        return devueltoAceptado;
    }

    public void setDevueltoAceptado(Integer devueltoAceptado) {
        this.devueltoAceptado = devueltoAceptado;
    }

    public Integer getDisponible() {
        return disponible;
    }

    public void setDisponible(Integer disponible) {
        this.disponible = disponible;
    }

    public BigDecimal getPrecioUnitarioOriginal() {
        return precioUnitarioOriginal;
    }

    public void setPrecioUnitarioOriginal(BigDecimal precioUnitarioOriginal) {
        this.precioUnitarioOriginal = precioUnitarioOriginal;
    }
}
