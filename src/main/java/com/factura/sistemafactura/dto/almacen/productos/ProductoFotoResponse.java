package com.factura.sistemafactura.dto.almacen.productos;

public class ProductoFotoResponse {
    private String url;
    private String key;
    private boolean tieneFoto;

    public ProductoFotoResponse() {
    }

    public ProductoFotoResponse(String url, boolean tieneFoto) {
        this.url = url;
        this.tieneFoto = tieneFoto;
    }

    public ProductoFotoResponse(String url, String key, boolean tieneFoto) {
        this.url = url;
        this.key = key;
        this.tieneFoto = tieneFoto;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public boolean isTieneFoto() {
        return tieneFoto;
    }

    public void setTieneFoto(boolean tieneFoto) {
        this.tieneFoto = tieneFoto;
    }
}
