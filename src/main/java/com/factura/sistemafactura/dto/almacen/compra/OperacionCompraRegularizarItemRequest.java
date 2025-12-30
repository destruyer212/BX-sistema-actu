package com.factura.sistemafactura.dto.almacen.compra;

import java.math.BigDecimal;

public class OperacionCompraRegularizarItemRequest {

    private Long movimientoStockId;
    private BigDecimal costoUnitario;

    public Long getMovimientoStockId() {
        return movimientoStockId;
    }

    public void setMovimientoStockId(Long movimientoStockId) {
        this.movimientoStockId = movimientoStockId;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }
}
