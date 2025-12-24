package com.factura.sistemafactura.dto.facturacion.comprobante;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public class ComprobanteVentaDetalleRequest {
    @NotNull
    private Long productoId;
    @NotNull
    @Min(1)
    private Integer cantidad;
    @NotNull
    private BigDecimal precioUnitario;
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

    public String getPrecioTipo() {
        return precioTipo;
    }

    public void setPrecioTipo(String precioTipo) {
        this.precioTipo = precioTipo;
    }
}
