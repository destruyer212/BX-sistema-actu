package com.factura.sistemafactura.service.sunat;

public class SunatBajaException extends RuntimeException {

    private final String traceId;
    private final String paso;
    private final String detalle;

    public SunatBajaException(String traceId, String paso, String detalle, Throwable cause) {
        super(detalle, cause);
        this.traceId = traceId;
        this.paso = paso;
        this.detalle = detalle;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getPaso() {
        return paso;
    }

    public String getDetalle() {
        return detalle;
    }
}
