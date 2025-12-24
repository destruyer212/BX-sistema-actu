package com.factura.sistemafactura.dto.almacen.stock;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public class StockEvent {
    private String type;
    private Instant timestamp;
    private List<Long> productoIds;
    private List<Long> almacenIds;
    private Long movimientoId;

    public StockEvent() {
    }

    public StockEvent(String type, Collection<Long> productoIds, Collection<Long> almacenIds, Long movimientoId) {
        this.type = type;
        this.timestamp = Instant.now();
        this.productoIds = productoIds != null ? List.copyOf(productoIds) : List.of();
        this.almacenIds = almacenIds != null ? List.copyOf(almacenIds) : List.of();
        this.movimientoId = movimientoId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public List<Long> getProductoIds() {
        return productoIds;
    }

    public void setProductoIds(List<Long> productoIds) {
        this.productoIds = productoIds;
    }

    public List<Long> getAlmacenIds() {
        return almacenIds;
    }

    public void setAlmacenIds(List<Long> almacenIds) {
        this.almacenIds = almacenIds;
    }

    public Long getMovimientoId() {
        return movimientoId;
    }

    public void setMovimientoId(Long movimientoId) {
        this.movimientoId = movimientoId;
    }
}
