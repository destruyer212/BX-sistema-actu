package com.factura.sistemafactura.dto.inventario.pendientes;

import java.util.List;

public class InventarioPendienteProductoResponse {
    private Long productoId;
    private String codigo;
    private String nombre;
    private List<InventarioPendienteStockResponse> stocks;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public List<InventarioPendienteStockResponse> getStocks() {
        return stocks;
    }

    public void setStocks(List<InventarioPendienteStockResponse> stocks) {
        this.stocks = stocks;
    }
}
