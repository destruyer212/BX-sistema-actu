package com.factura.sistemafactura.dto.sunat;

public class SunatDebugResponse {
    private SunatUblView ubl;
    private String source;

    public SunatUblView getUbl() {
        return ubl;
    }

    public void setUbl(SunatUblView ubl) {
        this.ubl = ubl;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
