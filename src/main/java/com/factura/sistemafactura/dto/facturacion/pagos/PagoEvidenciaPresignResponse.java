package com.factura.sistemafactura.dto.facturacion.pagos;

public class PagoEvidenciaPresignResponse {

    private String url;
    private int expiraEnMinutos;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public int getExpiraEnMinutos() {
        return expiraEnMinutos;
    }

    public void setExpiraEnMinutos(int expiraEnMinutos) {
        this.expiraEnMinutos = expiraEnMinutos;
    }
}
