package com.factura.sistemafactura.dto.almacen.stock;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public class MovimientoRequest {
    @NotNull
    private Long productoId;
    @NotNull
    private Long almacenId;
    @NotNull
    private Long tipoMovimientoId;
    @NotNull
    @Min(1)
    private Integer cantidad;
    private String motivo;
    private String detalle;
    private Boolean salida; // true si descuenta stock (para traslados/ajustes negativos)
    private Long proveedorId;
    private BigDecimal costoUnitario;
    private List<String> comprobantes;
    private String fotoProducto;
    private Long operacionCompraId;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public Long getTipoMovimientoId() {
        return tipoMovimientoId;
    }

    public void setTipoMovimientoId(Long tipoMovimientoId) {
        this.tipoMovimientoId = tipoMovimientoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Boolean getSalida() {
        return salida;
    }

    public void setSalida(Boolean salida) {
        this.salida = salida;
    }

    public Long getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Long proveedorId) {
        this.proveedorId = proveedorId;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public List<String> getComprobantes() {
        return comprobantes;
    }

    public void setComprobantes(List<String> comprobantes) {
        this.comprobantes = comprobantes;
    }

    public String getFotoProducto() {
        return fotoProducto;
    }

    public void setFotoProducto(String fotoProducto) {
        this.fotoProducto = fotoProducto;
    }

    public Long getOperacionCompraId() {
        return operacionCompraId;
    }

    public void setOperacionCompraId(Long operacionCompraId) {
        this.operacionCompraId = operacionCompraId;
    }

}
