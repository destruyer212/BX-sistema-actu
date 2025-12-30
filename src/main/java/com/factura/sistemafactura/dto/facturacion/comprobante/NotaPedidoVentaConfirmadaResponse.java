package com.factura.sistemafactura.dto.facturacion.comprobante;

import java.time.LocalDateTime;
import java.util.List;

public class NotaPedidoVentaConfirmadaResponse {
    private Long notaPedidoId;
    private boolean ventaConfirmada;
    private LocalDateTime fechaVentaConfirmada;
    private Long ventaConfirmadaPorId;
    private String ventaConfirmadaPorNombre;
    private String motivoVentaConfirmada;
    private int movimientosCreados;
    private int totalUnidades;
    private List<Long> movimientoStockIds;
    private String resumen;

    public Long getNotaPedidoId() {
        return notaPedidoId;
    }

    public void setNotaPedidoId(Long notaPedidoId) {
        this.notaPedidoId = notaPedidoId;
    }

    public boolean isVentaConfirmada() {
        return ventaConfirmada;
    }

    public void setVentaConfirmada(boolean ventaConfirmada) {
        this.ventaConfirmada = ventaConfirmada;
    }

    public LocalDateTime getFechaVentaConfirmada() {
        return fechaVentaConfirmada;
    }

    public void setFechaVentaConfirmada(LocalDateTime fechaVentaConfirmada) {
        this.fechaVentaConfirmada = fechaVentaConfirmada;
    }

    public Long getVentaConfirmadaPorId() {
        return ventaConfirmadaPorId;
    }

    public void setVentaConfirmadaPorId(Long ventaConfirmadaPorId) {
        this.ventaConfirmadaPorId = ventaConfirmadaPorId;
    }

    public String getVentaConfirmadaPorNombre() {
        return ventaConfirmadaPorNombre;
    }

    public void setVentaConfirmadaPorNombre(String ventaConfirmadaPorNombre) {
        this.ventaConfirmadaPorNombre = ventaConfirmadaPorNombre;
    }

    public String getMotivoVentaConfirmada() {
        return motivoVentaConfirmada;
    }

    public void setMotivoVentaConfirmada(String motivoVentaConfirmada) {
        this.motivoVentaConfirmada = motivoVentaConfirmada;
    }

    public int getMovimientosCreados() {
        return movimientosCreados;
    }

    public void setMovimientosCreados(int movimientosCreados) {
        this.movimientosCreados = movimientosCreados;
    }

    public int getTotalUnidades() {
        return totalUnidades;
    }

    public void setTotalUnidades(int totalUnidades) {
        this.totalUnidades = totalUnidades;
    }

    public List<Long> getMovimientoStockIds() {
        return movimientoStockIds;
    }

    public void setMovimientoStockIds(List<Long> movimientoStockIds) {
        this.movimientoStockIds = movimientoStockIds;
    }

    public String getResumen() {
        return resumen;
    }

    public void setResumen(String resumen) {
        this.resumen = resumen;
    }
}
