package com.factura.sistemafactura.dto.almacen.productos;

public class ProductoFotoResponse {
    private String url;
    private boolean tieneFoto;

    public ProductoFotoResponse() {
    }

    public ProductoFotoResponse(String url, boolean tieneFoto) {
        this.url = url;
        this.tieneFoto = tieneFoto;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public boolean isTieneFoto() {
        return tieneFoto;
    }

    public void setTieneFoto(boolean tieneFoto) {
        this.tieneFoto = tieneFoto;
    }
}
