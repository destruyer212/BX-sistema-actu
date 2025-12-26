package com.factura.sistemafactura.dto.inventario.matriz;

import java.util.List;

public class InventarioMatrizItemResponse {
    private Long productoId;
    private String codigo;
    private String nombre;
    private String foto;
    private Boolean tieneFoto;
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

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public Boolean getTieneFoto() {
        return tieneFoto;
    }

    public void setTieneFoto(Boolean tieneFoto) {
        this.tieneFoto = tieneFoto;
    }

    public List<InventarioMatrizCeldaResponse> getCeldas() {
        return celdas;
    }

    public void setCeldas(List<InventarioMatrizCeldaResponse> celdas) {
        this.celdas = celdas;
    }
}
