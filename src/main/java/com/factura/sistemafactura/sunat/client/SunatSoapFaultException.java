package com.factura.sistemafactura.sunat.client;

public class SunatSoapFaultException extends RuntimeException {

    private final String faultString;

    public SunatSoapFaultException(String faultString, Throwable cause) {
        super(faultString, cause);
        this.faultString = faultString;
    }

    public String getFaultString() {
        return faultString;
    }
}
