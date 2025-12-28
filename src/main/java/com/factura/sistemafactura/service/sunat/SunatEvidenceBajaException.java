package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.dto.sunat.ComprobanteBajaSunatResponse;

public class SunatEvidenceBajaException extends RuntimeException {

    private final ComprobanteBajaSunatResponse response;
    private final String warning;

    public SunatEvidenceBajaException(ComprobanteBajaSunatResponse response, String warning) {
        super(warning);
        this.response = response;
        this.warning = warning;
    }

    public ComprobanteBajaSunatResponse getResponse() {
        return response;
    }

    public String getWarning() {
        return warning;
    }
}
