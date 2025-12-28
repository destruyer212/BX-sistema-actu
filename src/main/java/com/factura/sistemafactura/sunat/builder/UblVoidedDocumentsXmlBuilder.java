package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.exception.business.ConflictException;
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
    private static final String MSG_INCONSISTENCIA_TIPO_SERIE = "Inconsistencia tipo/serie del comprobante en BAJA";
    private static final String MSG_TIPO_SERIE_INDETERMINADO = "No se pudo determinar tipo/serie del comprobante en BAJA";

    private final EmisorProperties emisorProperties;

    public UblVoidedDocumentsXmlBuilder(EmisorProperties emisorProperties) {
        this.emisorProperties = emisorProperties;
    }

    public String buildVoidedDocumentsXml(ComprobanteVenta comprobante,
            String voidedId,
            LocalDate referenceDate,
            LocalDate issueDate,
            String motivo) {
        VoidedLineInfo lineInfo = resolveVoidedLineInfo(comprobante);
        return buildVoidedDocumentsXml(comprobante, voidedId, referenceDate, issueDate, motivo, lineInfo);
    }

    public String buildVoidedDocumentsXml(ComprobanteVenta comprobante,
            String voidedId,
            LocalDate referenceDate,
            LocalDate issueDate,
            String motivo,
            VoidedLineInfo lineInfo) {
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
            appendVoidedLine(doc, root, motivo, lineInfo);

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

    public VoidedLineInfo resolveVoidedLineInfo(ComprobanteVenta comprobante) {
        if (comprobante == null) {
            throw new ConflictException(MSG_TIPO_SERIE_INDETERMINADO);
        }
        String serie = normalize(comprobante.getSerie());
        String numero = normalize(comprobante.getNumero());
        String serieFromNumero = serie == null ? parseSerieFromNumero(numero) : null;
        String resolvedSerie = serie != null ? serie : serieFromNumero;
        if (resolvedSerie == null) {
            throw new ConflictException(MSG_TIPO_SERIE_INDETERMINADO);
        }

        TipoComprobanteVenta tipoComp = normalizeTipo(comprobante.getTipo());
        TipoComprobanteVenta tipoSerie = resolveTipoFromPrefix(resolvedSerie);
        if (tipoComp != null && tipoSerie != null && tipoComp != tipoSerie) {
            throw new ConflictException(MSG_INCONSISTENCIA_TIPO_SERIE);
        }

        TipoComprobanteVenta resolvedTipo = tipoComp != null ? tipoComp : tipoSerie;
        if (resolvedTipo == null) {
            resolvedTipo = resolveTipoFromPrefix(numero);
        }
        if (resolvedTipo == null) {
            throw new ConflictException(MSG_TIPO_SERIE_INDETERMINADO);
        }

        String documentTypeCode = resolveTipoCode(resolvedTipo);
        String documentNumberId = resolveCorrelativo(comprobante);
        return new VoidedLineInfo(documentTypeCode, resolvedSerie, documentNumberId);
    }

    private void appendVoidedLine(Document doc, Element root, String motivo, VoidedLineInfo lineInfo) {
        Element line = doc.createElementNS(NS_SAC, "sac:VoidedDocumentsLine");
        root.appendChild(line);
        appendText(doc, line, NS_CBC, "LineID", "1");

        appendText(doc, line, NS_CBC, "DocumentTypeCode", lineInfo.getDocumentTypeCode());

        Element serie = doc.createElementNS(NS_SAC, "sac:DocumentSerialID");
        serie.setTextContent(lineInfo.getDocumentSerialId());
        line.appendChild(serie);

        Element correlativo = doc.createElementNS(NS_SAC, "sac:DocumentNumberID");
        correlativo.setTextContent(lineInfo.getDocumentNumberId());
        line.appendChild(correlativo);

        Element motivoEl = doc.createElementNS(NS_SAC, "sac:VoidReasonDescription");
        motivoEl.setTextContent(motivo != null ? motivo : "");
        line.appendChild(motivoEl);
    }

    private String resolveCorrelativo(ComprobanteVenta comprobante) {
        if (comprobante == null || comprobante.getCorrelativo() == null) {
            return "";
        }
        return String.valueOf(comprobante.getCorrelativo());
    }

    private TipoComprobanteVenta normalizeTipo(TipoComprobanteVenta tipo) {
        if (tipo == TipoComprobanteVenta.FACTURA || tipo == TipoComprobanteVenta.BOLETA) {
            return tipo;
        }
        return null;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isBlank() ? null : normalized;
    }

    private String parseSerieFromNumero(String numero) {
        if (numero == null) {
            return null;
        }
        String cleaned = numero.trim();
        int idx = cleaned.indexOf("-");
        if (idx <= 0) {
            return null;
        }
        String serie = cleaned.substring(0, idx).trim();
        return serie.isBlank() ? null : serie;
    }

    private TipoComprobanteVenta resolveTipoFromPrefix(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        char first = Character.toUpperCase(value.trim().charAt(0));
        if (first == 'F') {
            return TipoComprobanteVenta.FACTURA;
        }
        if (first == 'B') {
            return TipoComprobanteVenta.BOLETA;
        }
        return null;
    }

    private String resolveTipoCode(TipoComprobanteVenta tipo) {
        return tipo == TipoComprobanteVenta.FACTURA ? "01" : "03";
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

    public static final class VoidedLineInfo {
        private final String documentTypeCode;
        private final String documentSerialId;
        private final String documentNumberId;

        public VoidedLineInfo(String documentTypeCode, String documentSerialId, String documentNumberId) {
            this.documentTypeCode = documentTypeCode;
            this.documentSerialId = documentSerialId;
            this.documentNumberId = documentNumberId;
        }

        public String getDocumentTypeCode() {
            return documentTypeCode;
        }

        public String getDocumentSerialId() {
            return documentSerialId;
        }

        public String getDocumentNumberId() {
            return documentNumberId;
        }
    }
}
