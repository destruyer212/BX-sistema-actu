package com.factura.sistemafactura.dto.facturacion.pagos;

public class PagoEvidenciaRequest {

    private String url;
    private String nombre;
    private String mime;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getMime() {
        return mime;
    }

    public void setMime(String mime) {
        this.mime = mime;
    }
}
