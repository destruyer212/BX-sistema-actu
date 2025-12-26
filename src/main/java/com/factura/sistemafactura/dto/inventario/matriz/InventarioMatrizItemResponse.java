package com.factura.sistemafactura.dto.inventario.matriz;

import java.util.List;

public class InventarioMatrizItemResponse {
    private Long productoId;
    private String codigo;
    private String nombre;
    private List<InventarioMatrizCeldaResponse> celdas;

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

    public List<InventarioMatrizCeldaResponse> getCeldas() {
        return celdas;
    }

    public void setCeldas(List<InventarioMatrizCeldaResponse> celdas) {
        this.celdas = celdas;
    }
}
