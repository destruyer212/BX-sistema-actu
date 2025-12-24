package com.factura.sistemafactura.dto.common;

public class NumeroDocumento {
    private String serie;
    private Integer correlativo;
    private String numero;

    public NumeroDocumento() {
    }

    public NumeroDocumento(String serie, Integer correlativo, String numero) {
        this.serie = serie;
        this.correlativo = correlativo;
        this.numero = numero;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Integer getCorrelativo() {
        return correlativo;
    }

    public void setCorrelativo(Integer correlativo) {
        this.correlativo = correlativo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }
}
