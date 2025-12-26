package com.factura.sistemafactura.dto.inventario.matriz;

import java.util.List;

public class InventarioMatrizResponse {

    private List<InventarioMatrizAlmacenResponse> almacenes;
    private List<InventarioMatrizItemResponse> items;
    private InventarioMatrizMetadataResponse metadata;
    private int hiddenCount;
    private List<Long> hiddenProductos;

    public List<InventarioMatrizAlmacenResponse> getAlmacenes() {
        return almacenes;
    }

    public void setAlmacenes(List<InventarioMatrizAlmacenResponse> almacenes) {
        this.almacenes = almacenes;
    }

    public List<InventarioMatrizItemResponse> getItems() {
        return items;
    }

    public void setItems(List<InventarioMatrizItemResponse> items) {
        this.items = items;
    }

    public InventarioMatrizMetadataResponse getMetadata() {
        return metadata;
    }

    public void setMetadata(InventarioMatrizMetadataResponse metadata) {
        this.metadata = metadata;
    }

    public int getHiddenCount() {
        return hiddenCount;
    }

    public void setHiddenCount(int hiddenCount) {
        this.hiddenCount = hiddenCount;
    }

    public List<Long> getHiddenProductos() {
        return hiddenProductos;
    }

    public void setHiddenProductos(List<Long> hiddenProductos) {
        this.hiddenProductos = hiddenProductos;
    }
}
