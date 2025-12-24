package com.factura.sistemafactura.sunat.client;

import org.apache.wss4j.common.WSS4JConstants;
import org.apache.wss4j.dom.message.WSSecHeader;
import org.apache.wss4j.dom.message.WSSecUsernameToken;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConnection;
import jakarta.xml.soap.SOAPConnectionFactory;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPMessage;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class SunatSoapClient {

    public byte[] sendBill(String url, String username, String password, String fileName, byte[] zipBytes) {
        try {
            MessageFactory messageFactory = MessageFactory.newInstance();
            SOAPMessage message = messageFactory.createMessage();
            SOAPEnvelope envelope = message.getSOAPPart().getEnvelope();
            envelope.addNamespaceDeclaration("ser", "http://service.sunat.gob.pe");

            SOAPBody body = envelope.getBody();
            SOAPElement sendBill = body.addChildElement("sendBill", "ser");
            sendBill.addChildElement("fileName").addTextNode(fileName);
            String contentFile = Base64.getEncoder().encodeToString(zipBytes);
            sendBill.addChildElement("contentFile").addTextNode(contentFile);

            addUsernameToken(message, username, password);
            message.saveChanges();

            SOAPConnection connection = SOAPConnectionFactory.newInstance().createConnection();
            SOAPMessage response = connection.call(message, url);
            connection.close();

            SOAPBody responseBody = response.getSOAPBody();
            SOAPElement responseEl = (SOAPElement) responseBody.getFirstChild();
            if (responseEl == null) {
                return new byte[0];
            }
            SOAPElement appResponseEl = (SOAPElement) responseEl.getElementsByTagName("applicationResponse").item(0);
            if (appResponseEl == null) {
                return new byte[0];
            }
            String base64 = appResponseEl.getTextContent();
            return Base64.getDecoder().decode(base64.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            String faultString = ex.getMessage();
            if (faultString != null && faultString.toLowerCase().contains("fault")) {
                throw new SunatSoapFaultException(faultString, ex);
            }
            throw new IllegalStateException("Error enviando comprobante a SUNAT", ex);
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
}
