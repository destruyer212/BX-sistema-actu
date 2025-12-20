package com.factura.sistemafactura.dto;

import java.math.BigDecimal;
import java.util.List;

public class NotaPedidoDetalleResponse {
    private Long productoId;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal total;
    private List<RetirosDetalleResponse> retiros;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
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

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public List<RetirosDetalleResponse> getRetiros() {
        return retiros;
    }

    public void setRetiros(List<RetirosDetalleResponse> retiros) {
        this.retiros = retiros;
    }
}
