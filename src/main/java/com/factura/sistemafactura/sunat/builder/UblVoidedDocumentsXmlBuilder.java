package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public class UblVoidedDocumentsXmlBuilder {

    private static final String NS_VOIDED = "urn:sunat:names:specification:ubl:peru:schema:xsd:VoidedDocuments-1";
    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    private static final String NS_EXT = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
    private static final String NS_SAC = "urn:sunat:names:specification:ubl:peru:schema:xsd:SunatAggregateComponents-1";
    private static final String NS_DS = "http://www.w3.org/2000/09/xmldsig#";

    private final EmisorProperties emisorProperties;

    public UblVoidedDocumentsXmlBuilder(EmisorProperties emisorProperties) {
        this.emisorProperties = emisorProperties;
    }

    public String buildVoidedDocumentsXml(ComprobanteVenta comprobante,
            String voidedId,
            LocalDate referenceDate,
            LocalDate issueDate,
            String motivo) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element root = doc.createElementNS(NS_VOIDED, "VoidedDocuments");
            root.setAttribute("xmlns:cac", NS_CAC);
            root.setAttribute("xmlns:cbc", NS_CBC);
            root.setAttribute("xmlns:ext", NS_EXT);
            root.setAttribute("xmlns:sac", NS_SAC);
            root.setAttribute("xmlns:ds", NS_DS);
            doc.appendChild(root);

            appendExtensions(doc, root);
            appendText(doc, root, NS_CBC, "UBLVersionID", "2.0");
            appendText(doc, root, NS_CBC, "CustomizationID", "1.0");
            appendText(doc, root, NS_CBC, "ID", voidedId);
            appendText(doc, root, NS_CBC, "ReferenceDate", referenceDate != null ? referenceDate.toString() : LocalDate.now().toString());
            appendText(doc, root, NS_CBC, "IssueDate", issueDate != null ? issueDate.toString() : LocalDate.now().toString());

            appendSignature(doc, root, emisorProperties);
            appendSupplier(doc, root, emisorProperties);
            appendVoidedLine(doc, root, comprobante, motivo);

            return serialize(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo construir XML de baja", ex);
        }
    }

    private void appendExtensions(Document doc, Element root) {
        Element extensions = doc.createElementNS(NS_EXT, "ext:UBLExtensions");
        Element signatureExtension = doc.createElementNS(NS_EXT, "ext:UBLExtension");
        Element signatureContent = doc.createElementNS(NS_EXT, "ext:ExtensionContent");
        signatureExtension.appendChild(signatureContent);
        extensions.appendChild(signatureExtension);
        root.appendChild(extensions);
    }

    private void appendSignature(Document doc, Element root, EmisorProperties emisor) {
        Element signature = doc.createElementNS(NS_CAC, "cac:Signature");
        root.appendChild(signature);
        String ruc = emisor != null ? emisor.getRuc() : null;
        appendText(doc, signature, NS_CBC, "ID", safe(ruc != null ? ruc + "-SIGN" : null, "SIGN"));
        Element signParty = doc.createElementNS(NS_CAC, "cac:SignatoryParty");
        signature.appendChild(signParty);
        Element partyName = doc.createElementNS(NS_CAC, "cac:PartyName");
        signParty.appendChild(partyName);
        appendText(doc, partyName, NS_CBC, "Name", safe(emisor != null ? emisor.getRazonSocial() : null, "EMISOR"));
        Element attach = doc.createElementNS(NS_CAC, "cac:DigitalSignatureAttachment");
        signature.appendChild(attach);
        Element extRef = doc.createElementNS(NS_CAC, "cac:ExternalReference");
        attach.appendChild(extRef);
        appendText(doc, extRef, NS_CBC, "URI", "#SIGN");
    }

    private void appendSupplier(Document doc, Element root, EmisorProperties emisor) {
        Element supplier = doc.createElementNS(NS_CAC, "cac:AccountingSupplierParty");
        root.appendChild(supplier);
        String ruc = emisor != null ? emisor.getRuc() : null;
        String razonSocial = emisor != null ? emisor.getRazonSocial() : null;
        String razonLimpia = limpiarTexto(razonSocial);
        if (ruc == null || ruc.isBlank()) {
            throw new IllegalStateException("Falta RUC del emisor para VoidedDocuments");
        }
        if (razonLimpia == null || razonLimpia.isBlank()) {
            throw new IllegalStateException("Falta razón social del emisor para VoidedDocuments");
        }

        appendText(doc, supplier, NS_CBC, "CustomerAssignedAccountID", ruc);
        appendText(doc, supplier, NS_CBC, "AdditionalAccountID", "6");

        Element party = doc.createElementNS(NS_CAC, "cac:Party");
        supplier.appendChild(party);
        Element legal = doc.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        party.appendChild(legal);
        appendText(doc, legal, NS_CBC, "RegistrationName", razonLimpia);
    }

    private void appendVoidedLine(Document doc, Element root, ComprobanteVenta comprobante, String motivo) {
        Element line = doc.createElementNS(NS_SAC, "sac:VoidedDocumentsLine");
        root.appendChild(line);
        appendText(doc, line, NS_CBC, "LineID", "1");

        String tipoDocumento = resolveTipoDocumento(comprobante);
        appendText(doc, line, NS_CBC, "DocumentTypeCode", tipoDocumento);

        Element serie = doc.createElementNS(NS_SAC, "sac:DocumentSerialID");
        serie.setTextContent(comprobante != null && comprobante.getSerie() != null ? comprobante.getSerie() : "");
        line.appendChild(serie);

        Element correlativo = doc.createElementNS(NS_SAC, "sac:DocumentNumberID");
        correlativo.setTextContent(resolveCorrelativo(comprobante));
        line.appendChild(correlativo);

        Element motivoEl = doc.createElementNS(NS_SAC, "sac:VoidReasonDescription");
        motivoEl.setTextContent(motivo != null ? motivo : "");
        line.appendChild(motivoEl);
    }

    private String resolveTipoDocumento(ComprobanteVenta comprobante) {
        TipoComprobanteVenta tipo = comprobante != null ? comprobante.getTipo() : null;
        if (tipo == TipoComprobanteVenta.FACTURA) {
            return "01";
        }
        return "03";
    }

    private String resolveCorrelativo(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getCorrelativo() == null) {
            return "";
        }
        return String.valueOf(comprobante.getCorrelativo());
    }

    private Element appendText(Document doc, Element parent, String ns, String localName, String value) {
        Element el = doc.createElementNS(ns, "cbc:" + localName);
        el.setTextContent(value == null ? "" : value);
        parent.appendChild(el);
        return el;
    }

    private String safe(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String limpiarTexto(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim().replaceAll("[^\\x20-\\x7E]", "");
        return cleaned.isBlank() ? null : cleaned;
    }

    private String serialize(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        transformer.transform(new DOMSource(doc), new StreamResult(out));
        return out.toString(StandardCharsets.UTF_8);
    }
}
