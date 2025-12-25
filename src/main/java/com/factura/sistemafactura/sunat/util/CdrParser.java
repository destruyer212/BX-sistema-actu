package com.factura.sistemafactura.sunat.util;

import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class CdrParser {

    public CdrResponse parse(byte[] xmlBytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Document doc = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xmlBytes));
            String code = findFirst(doc, "ResponseCode");
            String desc = findFirst(doc, "Description");
            return new CdrResponse(code, desc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo parsear CDR", ex);
        }
    }

    public ZipExtraction extractXmlFromZip(byte[] zipBytes) {
        List<String> entries = new ArrayList<>();
        String selectedName = null;
        byte[] selectedBytes = null;
        if (zipBytes == null || zipBytes.length == 0) {
            return new ZipExtraction(null, entries, null);
        }
        try (ByteArrayInputStream in = new ByteArrayInputStream(zipBytes);
             ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();
                if (name != null) {
                    entries.add(name);
                }
                if (entry.isDirectory() || name == null) {
                    continue;
                }
                String lower = name.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".xml")) {
                    continue;
                }
                byte[] bytes = readAllBytes(zis);
                if (selectedName == null || (name.startsWith("R-") && !selectedName.startsWith("R-"))) {
                    selectedName = name;
                    selectedBytes = bytes;
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo leer ZIP", ex);
        }
        return new ZipExtraction(selectedBytes, entries, selectedName);
    }

    private byte[] readAllBytes(ZipInputStream zis) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = zis.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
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

    public static class ZipExtraction {
        private final byte[] xmlBytes;
        private final List<String> entries;
        private final String xmlEntryName;

        public ZipExtraction(byte[] xmlBytes, List<String> entries, String xmlEntryName) {
            this.xmlBytes = xmlBytes;
            this.entries = entries;
            this.xmlEntryName = xmlEntryName;
        }

        public byte[] getXmlBytes() {
            return xmlBytes;
        }

        public List<String> getEntries() {
            return entries;
        }

        public String getXmlEntryName() {
            return xmlEntryName;
        }
    }
}
