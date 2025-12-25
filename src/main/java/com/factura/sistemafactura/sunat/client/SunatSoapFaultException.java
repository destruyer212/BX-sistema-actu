package com.factura.sistemafactura.sunat.client;

public class SunatSoapFaultException extends RuntimeException {

    private final String faultCode;
    private final String faultString;
    private final String detail;
    private final String requestXml;
    private final String responseXml;

    public SunatSoapFaultException(String faultCode, String faultString, String detail,
            String requestXml, String responseXml, Throwable cause) {
        super(buildMessage(faultCode, faultString, detail), cause);
        this.faultCode = faultCode;
        this.faultString = faultString;
        this.detail = detail;
        this.requestXml = requestXml;
        this.responseXml = responseXml;
    }

    public String getFaultCode() {
        return faultCode;
    }

    public String getFaultString() {
        return faultString;
    }

    public String getDetail() {
        return detail;
    }

    public String getRequestXml() {
        return requestXml;
    }

    public String getResponseXml() {
        return responseXml;
    }

    private static String buildMessage(String faultCode, String faultString, String detail) {
        StringBuilder sb = new StringBuilder("SOAPFault");
        if (faultCode != null && !faultCode.isBlank()) {
            sb.append(" code=").append(faultCode.trim());
        }
        if (faultString != null && !faultString.isBlank()) {
            sb.append(" message=").append(faultString.trim());
        }
        if (detail != null && !detail.isBlank()) {
            sb.append(" detail=").append(detail.trim());
        }
        return sb.toString();
    }
}
