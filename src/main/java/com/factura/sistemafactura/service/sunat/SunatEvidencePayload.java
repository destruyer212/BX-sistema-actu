package com.factura.sistemafactura.service.sunat;

public class SunatEvidencePayload {

    private final String key;
    private final byte[] data;

    public SunatEvidencePayload(String key, byte[] data) {
        this.key = key;
        this.data = data;
    }

    public String getKey() {
        return key;
    }

    public byte[] getData() {
        return data;
    }
}
