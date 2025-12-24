package com.factura.sistemafactura.sunat.util;

import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class CdrParser {

    public CdrResponse parse(byte[] xmlBytes) {
        try {
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xmlBytes));
            String code = findFirst(doc, "ResponseCode");
            String desc = findFirst(doc, "Description");
            return new CdrResponse(code, desc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo parsear CDR", ex);
        }
    }

    private String findFirst(Document doc, String localName) {
        NodeList nodes = doc.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent();
        }
        return null;
    }

    public static class CdrResponse {
        private final String responseCode;
        private final String description;

        public CdrResponse(String responseCode, String description) {
            this.responseCode = responseCode;
            this.description = description;
        }

        public String getResponseCode() {
            return responseCode;
        }

        public String getDescription() {
            return description;
        }
    }
}
