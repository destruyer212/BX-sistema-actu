package com.factura.sistemafactura.service.sunat;

public interface SunatEvidenceStore {

    void putBytes(String key, byte[] data, String contentType);

    byte[] getBytes(String key);

    boolean exists(String key);
}
