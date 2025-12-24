package com.factura.sistemafactura.dto.facturacion.comprobante;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.util.List;

public class NotaPedidoDetalleRequest {
    @NotNull
    private Long productoId;
    @NotNull
    @Min(1)
    private Integer cantidad;
    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal precioUnitario;
    @Valid
    private List<NotaPedidoDetalleRetiroRequest> retiros;
    private String precioTipo;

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

    public List<NotaPedidoDetalleRetiroRequest> getRetiros() {
        return retiros;
    }

    public void setRetiros(List<NotaPedidoDetalleRetiroRequest> retiros) {
        this.retiros = retiros;
    }

    public String getPrecioTipo() {
        return precioTipo;
    }

    public void setPrecioTipo(String precioTipo) {
        this.precioTipo = precioTipo;
    }
}
