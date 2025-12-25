package com.factura.sistemafactura.sunat.client;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConnection;
import jakarta.xml.soap.SOAPConnectionFactory;
import jakarta.xml.soap.SOAPFault;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPMessage;
import org.apache.wss4j.common.WSS4JConstants;
import org.apache.wss4j.dom.message.WSSecHeader;
import org.apache.wss4j.dom.message.WSSecUsernameToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.w3c.dom.NodeList;

public class SunatSoapClient {

    private static final Logger log = LoggerFactory.getLogger(SunatSoapClient.class);

    public byte[] sendBill(String url, String username, String password, String fileName, byte[] zipBytes) {
        SoapResult result = sendBillWithTrace(url, username, password, fileName, zipBytes);
        return result != null ? result.getCdrZip() : new byte[0];
    }

    public SoapResult sendBillWithTrace(String url, String username, String password, String fileName, byte[] zipBytes) {
        SOAPConnection connection = null;
        SOAPMessage requestMessage = null;
        SOAPMessage responseMessage = null;
        try {
            MessageFactory messageFactory = MessageFactory.newInstance();
            requestMessage = messageFactory.createMessage();
            SOAPEnvelope envelope = requestMessage.getSOAPPart().getEnvelope();
            envelope.addNamespaceDeclaration("ser", "http://service.sunat.gob.pe");

            SOAPBody body = envelope.getBody();
            SOAPElement sendBill = body.addChildElement("sendBill", "ser");
            sendBill.addChildElement("fileName").addTextNode(fileName);
            String contentFile = Base64.getEncoder().encodeToString(zipBytes);
            sendBill.addChildElement("contentFile").addTextNode(contentFile);

            addUsernameToken(requestMessage, username, password);
            requestMessage.saveChanges();

            String requestXml = soapToString(requestMessage);
            connection = SOAPConnectionFactory.newInstance().createConnection();
            responseMessage = connection.call(requestMessage, url);

            SOAPBody responseBody = responseMessage.getSOAPBody();
            String responseXml = soapToString(responseMessage);
            if (responseBody != null && responseBody.hasFault()) {
                SOAPFault fault = responseBody.getFault();
                String faultCode = fault != null ? fault.getFaultCode() : null;
                String faultString = fault != null ? fault.getFaultString() : null;
                String detail = fault != null && fault.getDetail() != null ? fault.getDetail().getTextContent() : null;
                if (log.isDebugEnabled()) {
                    log.debug("[SUNAT][SOAP][FAULT] response={}", responseXml);
                }
                throw new SunatSoapFaultException(faultCode, faultString, detail, requestXml, responseXml, null);
            }

            NodeList appResponseNodes = responseBody != null
                    ? responseBody.getElementsByTagNameNS("*", "applicationResponse")
                    : null;
            if (appResponseNodes == null || appResponseNodes.getLength() == 0) {
                if (log.isDebugEnabled()) {
                    log.debug("[SUNAT][SOAP][SIN_APP_RESPONSE] response={}", responseXml);
                }
                return new SoapResult(new byte[0], requestXml, responseXml);
            }
            String base64 = appResponseNodes.item(0).getTextContent();
            if (base64 == null || base64.isBlank()) {
                if (log.isDebugEnabled()) {
                    log.debug("[SUNAT][SOAP][APP_RESPONSE_VACIO] response={}", responseXml);
                }
                return new SoapResult(new byte[0], requestXml, responseXml);
            }
            String trimmed = base64.trim();
            return new SoapResult(Base64.getDecoder().decode(trimmed.getBytes(StandardCharsets.UTF_8)),
                    requestXml, responseXml);
        } catch (Exception ex) {
            String faultString = ex.getMessage();
            if (faultString != null && faultString.toLowerCase().contains("fault")) {
                throw new SunatSoapFaultException(null, faultString, null, null, null, ex);
            }
            throw new IllegalStateException("Error enviando comprobante a SUNAT", ex);
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                } catch (Exception ex) {
                    log.warn("[SUNAT][SOAP] No se pudo cerrar conexion: {}", ex.getMessage());
                }
            }
        }
    }

    private void addUsernameToken(SOAPMessage message, String username, String password) throws Exception {
        WSSecHeader header = new WSSecHeader(message.getSOAPPart());
        header.insertSecurityHeader();
        WSSecUsernameToken token = new WSSecUsernameToken(header);
        token.setPasswordType(WSS4JConstants.PASSWORD_TEXT);
        token.setUserInfo(username, password);
        token.build();
    }

    private String soapToString(SOAPMessage message) {
        if (message == null) {
            return null;
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            message.writeTo(out);
            return out.toString(StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return null;
        }
    }

    public static String sanitizeSoap(String xml) {
        if (xml == null || xml.isBlank()) {
            return xml;
        }
        String sanitized = xml.replaceAll("(?s)(<wsse:Password[^>]*>)(.*?)(</wsse:Password>)", "$1***$3");
        sanitized = sanitized.replaceAll("(?s)(<Password[^>]*>)(.*?)(</Password>)", "$1***$3");
        sanitized = sanitized.replaceAll("(?s)(<contentFile[^>]*>)(.*?)(</contentFile>)", "$1***$3");
        return sanitized;
    }

    public static class SoapResult {
        private final byte[] cdrZip;
        private final String requestXml;
        private final String responseXml;

        public SoapResult(byte[] cdrZip, String requestXml, String responseXml) {
            this.cdrZip = cdrZip;
            this.requestXml = requestXml;
            this.responseXml = responseXml;
        }

        public byte[] getCdrZip() {
            return cdrZip;
        }

        public String getRequestXml() {
            return requestXml;
        }

        public String getResponseXml() {
            return responseXml;
        }
    }
}
