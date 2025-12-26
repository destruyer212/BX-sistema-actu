package com.factura.sistemafactura.dto.inventario.aprobacion;

import java.util.List;

public class InventarioConfirmarRequest {
    private Integer dias;
    private Long almacenId;
    private List<Long> productoIds;

    public Integer getDias() {
        return dias;
    }

    public void setDias(Integer dias) {
        this.dias = dias;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public List<Long> getProductoIds() {
        return productoIds;
    }

    public void setProductoIds(List<Long> productoIds) {
        this.productoIds = productoIds;
    }
}
