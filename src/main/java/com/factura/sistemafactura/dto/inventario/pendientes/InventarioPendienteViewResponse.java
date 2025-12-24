package com.factura.sistemafactura.dto.inventario.pendientes;

import java.util.List;

public class InventarioPendienteViewResponse {
    private List<InventarioAlmacenItemResponse> almacenesActivos;
    private List<InventarioPendienteProductoResponse> productos;
    private InventarioPendienteMetadataResponse metadata;

    public List<InventarioAlmacenItemResponse> getAlmacenesActivos() {
        return almacenesActivos;
    }

    public void setAlmacenesActivos(List<InventarioAlmacenItemResponse> almacenesActivos) {
        this.almacenesActivos = almacenesActivos;
    }

    public List<InventarioPendienteProductoResponse> getProductos() {
        return productos;
    }

    public void setProductos(List<InventarioPendienteProductoResponse> productos) {
        this.productos = productos;
    }

    public InventarioPendienteMetadataResponse getMetadata() {
        return metadata;
    }

    public void setMetadata(InventarioPendienteMetadataResponse metadata) {
        this.metadata = metadata;
    }
}
