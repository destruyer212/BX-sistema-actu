package com.factura.sistemafactura.dto.almacen.stock;

public class StockTrasladoResponse {
    private Long movimientoSalidaId;
    private Long movimientoEntradaId;
    private Integer stockOrigen;
    private Integer stockDestino;

    public Long getMovimientoSalidaId() {
        return movimientoSalidaId;
    }

    public void setMovimientoSalidaId(Long movimientoSalidaId) {
        this.movimientoSalidaId = movimientoSalidaId;
    }

    public Long getMovimientoEntradaId() {
        return movimientoEntradaId;
    }

    public void setMovimientoEntradaId(Long movimientoEntradaId) {
        this.movimientoEntradaId = movimientoEntradaId;
    }

    public Integer getStockOrigen() {
        return stockOrigen;
    }

    public void setStockOrigen(Integer stockOrigen) {
        this.stockOrigen = stockOrigen;
    }

    public Integer getStockDestino() {
        return stockDestino;
    }

    public void setStockDestino(Integer stockDestino) {
        this.stockDestino = stockDestino;
    }
}
