package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import com.factura.sistemafactura.entity.facturacion.NotaDebitoDetalle;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.sunat.model.AddressInfo;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class UblDebitNoteXmlBuilder {

    private static final String NS_DEBIT_NOTE = "urn:oasis:names:specification:ubl:schema:xsd:DebitNote-2";
    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    private static final String NS_EXT = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
    private static final String NS_SAC = "urn:sunat:names:specification:ubl:peru:schema:xsd:SunatAggregateComponents-1";
    private static final String NS_DS = "http://www.w3.org/2000/09/xmldsig#";

    private final EmisorProperties emisorProperties;

    public UblDebitNoteXmlBuilder(EmisorProperties emisorProperties) {
        this.emisorProperties = emisorProperties;
    }

    public String buildDebitNoteXml(NotaDebito nota, AddressInfo receptorAddress) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element debitNote = doc.createElementNS(NS_DEBIT_NOTE, "DebitNote");
            debitNote.setAttribute("xmlns:cac", NS_CAC);
            debitNote.setAttribute("xmlns:cbc", NS_CBC);
            debitNote.setAttribute("xmlns:ext", NS_EXT);
            debitNote.setAttribute("xmlns:sac", NS_SAC);
            debitNote.setAttribute("xmlns:ds", NS_DS);
            doc.appendChild(debitNote);

            Element additionalContent = appendExtensions(doc, debitNote);

            appendText(doc, debitNote, NS_CBC, "UBLVersionID", "2.1");
            appendText(doc, debitNote, NS_CBC, "CustomizationID", "2.0");
            appendText(doc, debitNote, NS_CBC, "ID", buildNumero(nota));
            appendText(doc, debitNote, NS_CBC, "IssueDate", resolveIssueDate(nota).toString());
            appendText(doc, debitNote, NS_CBC, "DocumentCurrencyCode", "PEN");
            appendText(doc, debitNote, NS_CBC, "LineCountNumeric", String.valueOf(countLines(nota)));

            appendAdditionalInformation(doc, additionalContent, nota);
            appendDiscrepancyResponse(doc, debitNote, nota);
            appendBillingReference(doc, debitNote, nota);
            appendSignature(doc, debitNote, emisorProperties);
            appendSupplier(doc, debitNote, emisorProperties);
            appendCustomer(doc, debitNote, nota.getComprobanteVenta(), receptorAddress);
            appendTaxTotal(doc, debitNote, nota);
            appendLegalTotals(doc, debitNote, nota.getSubtotal(), nota.getTotal());
            appendLines(doc, debitNote, nota);

            return serialize(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo construir XML UBL (Nota de debito)", ex);
        }
    }

    private Element appendExtensions(Document doc, Element root) {
        Element extensions = doc.createElementNS(NS_EXT, "ext:UBLExtensions");
        Element signatureExtension = doc.createElementNS(NS_EXT, "ext:UBLExtension");
        Element signatureContent = doc.createElementNS(NS_EXT, "ext:ExtensionContent");
        signatureExtension.appendChild(signatureContent);
        extensions.appendChild(signatureExtension);

        Element additionalExtension = doc.createElementNS(NS_EXT, "ext:UBLExtension");
        Element additionalContent = doc.createElementNS(NS_EXT, "ext:ExtensionContent");
        additionalExtension.appendChild(additionalContent);
        extensions.appendChild(additionalExtension);

        root.appendChild(extensions);
        return additionalContent;
    }

    private void appendAdditionalInformation(Document doc, Element content, NotaDebito nota) {
        if (content == null) {
            return;
        }
        Element infoEl = doc.createElementNS(NS_SAC, "sac:AdditionalInformation");
        content.appendChild(infoEl);

        IgvUblInfo igvInfo = resolveIgvInfo(nota);
        Element total = doc.createElementNS(NS_SAC, "sac:AdditionalMonetaryTotal");
        infoEl.appendChild(total);
        appendText(doc, total, NS_CBC, "ID", resolveAdditionalMonetaryTotalId(igvInfo));
        Element amount = appendText(doc, total, NS_CBC, "PayableAmount", formatAmount(resolveLineExtensionTotal(nota)));
        amount.setAttribute("currencyID", "PEN");
    }

    private void appendDiscrepancyResponse(Document doc, Element root, NotaDebito nota) {
        Element discrep = doc.createElementNS(NS_CAC, "cac:DiscrepancyResponse");
        root.appendChild(discrep);
        appendText(doc, discrep, NS_CBC, "ReferenceID", resolveComprobanteNumero(nota.getComprobanteVenta()));
        appendText(doc, discrep, NS_CBC, "ResponseCode", safe(nota.getMotivoCodigo(), "01"));
        appendText(doc, discrep, NS_CBC, "Description", safe(nota.getMotivoDescripcion(), "-"));
    }

    private void appendBillingReference(Document doc, Element root, NotaDebito nota) {
        Element billing = doc.createElementNS(NS_CAC, "cac:BillingReference");
        root.appendChild(billing);
        Element ref = doc.createElementNS(NS_CAC, "cac:InvoiceDocumentReference");
        billing.appendChild(ref);
        appendText(doc, ref, NS_CBC, "ID", resolveComprobanteNumero(nota.getComprobanteVenta()));
        appendText(doc, ref, NS_CBC, "DocumentTypeCode", resolveTipoDoc(nota.getComprobanteVenta()));
    }

    private void appendSignature(Document doc, Element root, EmisorProperties emisor) {
        Element signature = doc.createElementNS(NS_CAC, "cac:Signature");
        root.appendChild(signature);
        appendText(doc, signature, NS_CBC, "ID", emisor.getRuc() + "-SIGN");
        Element signParty = doc.createElementNS(NS_CAC, "cac:SignatoryParty");
        signature.appendChild(signParty);
        Element partyName = doc.createElementNS(NS_CAC, "cac:PartyName");
        signParty.appendChild(partyName);
        appendText(doc, partyName, NS_CBC, "Name", safe(emisor.getRazonSocial(), emisor.getRuc(), "EMISOR"));
        Element attach = doc.createElementNS(NS_CAC, "cac:DigitalSignatureAttachment");
        signature.appendChild(attach);
        Element extRef = doc.createElementNS(NS_CAC, "cac:ExternalReference");
        attach.appendChild(extRef);
        appendText(doc, extRef, NS_CBC, "URI", "#SIGN");
    }

    private void appendSupplier(Document doc, Element root, EmisorProperties emisor) {
        Element supplier = doc.createElementNS(NS_CAC, "cac:AccountingSupplierParty");
        root.appendChild(supplier);
        Element party = doc.createElementNS(NS_CAC, "cac:Party");
        supplier.appendChild(party);
        Element partyId = doc.createElementNS(NS_CAC, "cac:PartyIdentification");
        party.appendChild(partyId);
        Element id = appendText(doc, partyId, NS_CBC, "ID", emisor.getRuc());
        id.setAttribute("schemeID", "6");

        Element partyName = doc.createElementNS(NS_CAC, "cac:PartyName");
        party.appendChild(partyName);
        appendText(doc, partyName, NS_CBC, "Name", safe(emisor.getRazonSocial(), emisor.getRuc(), "EMISOR"));

        Element legal = doc.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        party.appendChild(legal);
        appendText(doc, legal, NS_CBC, "RegistrationName", safe(emisor.getRazonSocial(), emisor.getRuc(), "EMISOR"));

        Element address = doc.createElementNS(NS_CAC, "cac:RegistrationAddress");
        legal.appendChild(address);
        appendText(doc, address, NS_CBC, "ID", safe(emisor.getUbigeo(), "150101"));
        appendText(doc, address, NS_CBC, "AddressTypeCode", resolveLocalAnexo(emisor));
        appendTextIfPresent(doc, address, NS_CBC, "StreetName", emisor.getDireccion());
        appendTextIfPresent(doc, address, NS_CBC, "CityName", emisor.getProvincia());
        appendTextIfPresent(doc, address, NS_CBC, "CountrySubentity", emisor.getDepartamento());
        appendTextIfPresent(doc, address, NS_CBC, "District", emisor.getDistrito());
        String pais = emisor.getPais();
        if (pais != null && !pais.isBlank()) {
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", pais);
        }
    }

    private void appendCustomer(Document doc, Element root, ComprobanteVenta comp, AddressInfo addressInfo) {
        Element customer = doc.createElementNS(NS_CAC, "cac:AccountingCustomerParty");
        root.appendChild(customer);
        Element party = doc.createElementNS(NS_CAC, "cac:Party");
        customer.appendChild(party);
        Element partyId = doc.createElementNS(NS_CAC, "cac:PartyIdentification");
        party.appendChild(partyId);
        Element id = appendText(doc, partyId, NS_CBC, "ID", comp.getReceptorNumDoc());
        id.setAttribute("schemeID", comp.getReceptorTipoDoc());
        Element legal = doc.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        party.appendChild(legal);
        appendText(doc, legal, NS_CBC, "RegistrationName", comp.getReceptorNombre());

        if (addressInfo != null) {
            Element address = doc.createElementNS(NS_CAC, "cac:RegistrationAddress");
            legal.appendChild(address);
            appendText(doc, address, NS_CBC, "ID", addressInfo.getUbigeo());
            appendText(doc, address, NS_CBC, "StreetName", addressInfo.getDireccion());
            appendText(doc, address, NS_CBC, "CityName", addressInfo.getProvinciaNombre());
            appendText(doc, address, NS_CBC, "CountrySubentity", addressInfo.getDepartamentoNombre());
            appendText(doc, address, NS_CBC, "District", addressInfo.getDistritoNombre());
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", addressInfo.getPais());
        }
    }

    private void appendTaxTotal(Document doc, Element root, NotaDebito nota) {
        BigDecimal igv = nota.getIgv() != null ? nota.getIgv() : BigDecimal.ZERO;
        IgvUblInfo info = resolveIgvInfo(nota);
        String porcentaje = info.gravado ? "18.00" : "0.00";
        Element taxTotal = doc.createElementNS(NS_CAC, "cac:TaxTotal");
        root.appendChild(taxTotal);
        Element taxAmount = appendText(doc, taxTotal, NS_CBC, "TaxAmount", formatAmount(igv));
        taxAmount.setAttribute("currencyID", "PEN");
        Element subtotal = doc.createElementNS(NS_CAC, "cac:TaxSubtotal");
        taxTotal.appendChild(subtotal);
        Element taxableAmount = appendText(doc, subtotal, NS_CBC, "TaxableAmount", formatAmount(resolveLineExtensionTotal(nota)));
        taxableAmount.setAttribute("currencyID", "PEN");
        Element taxAmountLine = appendText(doc, subtotal, NS_CBC, "TaxAmount", formatAmount(igv));
        taxAmountLine.setAttribute("currencyID", "PEN");
        Element taxCategory = doc.createElementNS(NS_CAC, "cac:TaxCategory");
        subtotal.appendChild(taxCategory);
        appendText(doc, taxCategory, NS_CBC, "ID", info.category);
        appendText(doc, taxCategory, NS_CBC, "Percent", porcentaje);
        appendText(doc, taxCategory, NS_CBC, "TaxExemptionReasonCode", info.reasonCode);
        Element taxScheme = doc.createElementNS(NS_CAC, "cac:TaxScheme");
        taxCategory.appendChild(taxScheme);
        appendText(doc, taxScheme, NS_CBC, "ID", info.schemeId);
        appendText(doc, taxScheme, NS_CBC, "Name", info.schemeName);
        appendText(doc, taxScheme, NS_CBC, "TaxTypeCode", info.schemeCode);
    }

    private void appendLegalTotals(Document doc, Element root, BigDecimal subtotal, BigDecimal total) {
        Element legal = doc.createElementNS(NS_CAC, "cac:RequestedMonetaryTotal");
        root.appendChild(legal);
        Element lineExt = appendText(doc, legal, NS_CBC, "LineExtensionAmount", formatAmount(subtotal));
        lineExt.setAttribute("currencyID", "PEN");
        Element taxInc = appendText(doc, legal, NS_CBC, "TaxInclusiveAmount", formatAmount(total));
        taxInc.setAttribute("currencyID", "PEN");
        Element payable = appendText(doc, legal, NS_CBC, "PayableAmount", formatAmount(total));
        payable.setAttribute("currencyID", "PEN");
    }

    private void appendLines(Document doc, Element root, NotaDebito nota) {
        int line = 1;
        if (nota.getDetalles() == null) {
            return;
        }
        for (NotaDebitoDetalle det : nota.getDetalles()) {
            IgvUblInfo info = resolveIgvInfo(det);
            Element lineEl = doc.createElementNS(NS_CAC, "cac:DebitNoteLine");
            root.appendChild(lineEl);
            appendText(doc, lineEl, NS_CBC, "ID", String.valueOf(line++));
            Element qty = appendText(doc, lineEl, NS_CBC, "DebitedQuantity", String.valueOf(det.getCantidad()));
            qty.setAttribute("unitCode", "NIU");
            BigDecimal lineSubtotal = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
            BigDecimal igvLinea = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
            BigDecimal precioUnitarioXml = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            BigDecimal valorUnitario = resolveValorUnitario(lineSubtotal, det.getCantidad());
            Element lineExt = appendText(doc, lineEl, NS_CBC, "LineExtensionAmount", formatAmount(lineSubtotal));
            lineExt.setAttribute("currencyID", "PEN");

            Element pricing = doc.createElementNS(NS_CAC, "cac:PricingReference");
            lineEl.appendChild(pricing);
            Element alt = doc.createElementNS(NS_CAC, "cac:AlternativeConditionPrice");
            pricing.appendChild(alt);
            Element priceAmount = appendText(doc, alt, NS_CBC, "PriceAmount", formatAmount(precioUnitarioXml));
            priceAmount.setAttribute("currencyID", "PEN");
            appendText(doc, alt, NS_CBC, "PriceTypeCode", "01");

            Element taxTotal = doc.createElementNS(NS_CAC, "cac:TaxTotal");
            lineEl.appendChild(taxTotal);
            Element taxAmount = appendText(doc, taxTotal, NS_CBC, "TaxAmount", formatAmount(igvLinea));
            taxAmount.setAttribute("currencyID", "PEN");
            Element taxSubtotal = doc.createElementNS(NS_CAC, "cac:TaxSubtotal");
            taxTotal.appendChild(taxSubtotal);
            Element taxableAmount = appendText(doc, taxSubtotal, NS_CBC, "TaxableAmount", formatAmount(lineSubtotal));
            taxableAmount.setAttribute("currencyID", "PEN");
            Element taxAmountSub = appendText(doc, taxSubtotal, NS_CBC, "TaxAmount", formatAmount(igvLinea));
            taxAmountSub.setAttribute("currencyID", "PEN");
            Element taxCategory = doc.createElementNS(NS_CAC, "cac:TaxCategory");
            taxSubtotal.appendChild(taxCategory);
            appendText(doc, taxCategory, NS_CBC, "ID", info.category);
            BigDecimal porcentaje = det.getIgvPorcentaje();
            String porcentajeTexto = porcentaje != null ? porcentaje.setScale(2, RoundingMode.HALF_UP).toPlainString() : (info.gravado ? "18.00" : "0.00");
            appendText(doc, taxCategory, NS_CBC, "Percent", porcentajeTexto);
            appendText(doc, taxCategory, NS_CBC, "TaxExemptionReasonCode", info.reasonCode);
            Element taxScheme = doc.createElementNS(NS_CAC, "cac:TaxScheme");
            taxCategory.appendChild(taxScheme);
            appendText(doc, taxScheme, NS_CBC, "ID", info.schemeId);
            appendText(doc, taxScheme, NS_CBC, "Name", info.schemeName);
            appendText(doc, taxScheme, NS_CBC, "TaxTypeCode", info.schemeCode);

            Element item = doc.createElementNS(NS_CAC, "cac:Item");
            lineEl.appendChild(item);
            appendText(doc, item, NS_CBC, "Description", resolveDescripcion(det));

            Element price = doc.createElementNS(NS_CAC, "cac:Price");
            lineEl.appendChild(price);
            Element priceAmt = appendText(doc, price, NS_CBC, "PriceAmount", formatAmount(valorUnitario));
            priceAmt.setAttribute("currencyID", "PEN");
        }
    }

    private BigDecimal resolveValorUnitario(BigDecimal lineSubtotal, Integer cantidad) {
        if (lineSubtotal == null || cantidad == null || cantidad <= 0) {
            return BigDecimal.ZERO;
        }
        return lineSubtotal.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveLineExtensionTotal(NotaDebito nota) {
        if (nota == null) {
            return BigDecimal.ZERO;
        }
        if (nota.getSubtotal() != null) {
            return nota.getSubtotal();
        }
        BigDecimal total = BigDecimal.ZERO;
        if (nota.getDetalles() == null) {
            return total;
        }
        for (NotaDebitoDetalle det : nota.getDetalles()) {
            if (det == null) {
                continue;
            }
            BigDecimal line = det.getSubtotalItem();
            if (line != null) {
                total = total.add(line);
            }
        }
        return total;
    }

    private int countLines(NotaDebito nota) {
        if (nota == null || nota.getDetalles() == null) {
            return 0;
        }
        return nota.getDetalles().size();
    }

    private IgvUblInfo resolveIgvInfo(NotaDebito nota) {
        if (nota == null || nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            return IgvUblInfo.gravado();
        }
        IgvUblInfo base = null;
        boolean mezcla = false;
        Map<String, Integer> conteo = new LinkedHashMap<>();
        for (NotaDebitoDetalle det : nota.getDetalles()) {
            TipoIgv tipo = det.getProducto() != null ? det.getProducto().getTipoIgv() : null;
            String key = tipo != null ? tipo.name() : "GRAVADO";
            conteo.merge(key, 1, Integer::sum);
            IgvUblInfo actual = resolveIgvInfo(det);
            if (base == null) {
                base = actual;
            } else if (!base.category.equals(actual.category)) {
                mezcla = true;
            }
        }
        if (mezcla) {
            return IgvUblInfo.gravado();
        }
        return base != null ? base : IgvUblInfo.gravado();
    }

    private IgvUblInfo resolveIgvInfo(NotaDebitoDetalle det) {
        if (det == null) {
            return IgvUblInfo.gravado();
        }
        if (det.getProducto() == null) {
            BigDecimal porcentaje = det.getIgvPorcentaje();
            if (porcentaje == null || porcentaje.compareTo(BigDecimal.ZERO) <= 0) {
                return IgvUblInfo.inafecto();
            }
            return IgvUblInfo.gravado();
        }
        Boolean afecto = det.getProducto().getAfectoIgv();
        TipoIgv tipo = det.getProducto().getTipoIgv();
        if (tipo == TipoIgv.INAFECTO) {
            return IgvUblInfo.inafecto();
        }
        if (tipo == TipoIgv.EXONERADO) {
            return IgvUblInfo.exonerado();
        }
        if (afecto != null && !afecto) {
            return IgvUblInfo.exonerado();
        }
        return IgvUblInfo.gravado();
    }

    private String resolveAdditionalMonetaryTotalId(IgvUblInfo info) {
        if (info == null) {
            return "1001";
        }
        if ("O".equals(info.category)) {
            return "1002";
        }
        if ("E".equals(info.category)) {
            return "1003";
        }
        return "1001";
    }

    private Element appendText(Document doc, Element parent, String ns, String localName, String value) {
        Element el = doc.createElementNS(ns, "cbc:" + localName);
        el.setTextContent(value == null ? "" : value);
        parent.appendChild(el);
        return el;
    }

    private void appendTextIfPresent(Document doc, Element parent, String ns, String localName, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        appendText(doc, parent, ns, localName, value);
    }

    private String formatAmount(BigDecimal val) {
        if (val == null) {
            return "0.00";
        }
        return val.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String buildNumero(NotaDebito nota) {
        if (nota == null) {
            return "";
        }
        if (nota.getSerie() == null || nota.getCorrelativo() == null) {
            return "";
        }
        return nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
    }

    private String resolveComprobanteNumero(ComprobanteVenta comp) {
        if (comp == null) {
            return "";
        }
        if (comp.getNumero() != null && !comp.getNumero().isBlank()) {
            return comp.getNumero();
        }
        if (comp.getSerie() != null && comp.getCorrelativo() != null) {
            return comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        return "";
    }

    private String resolveTipoDoc(ComprobanteVenta comp) {
        if (comp == null || comp.getTipo() == null) {
            return "";
        }
        return comp.getTipo().name().equals("FACTURA") ? "01" : "03";
    }

    private String resolveDescripcion(NotaDebitoDetalle det) {
        if (det == null) {
            return "ITEM";
        }
        if (det.getDescripcion() != null && !det.getDescripcion().isBlank()) {
            return det.getDescripcion();
        }
        if (det.getProducto() != null && det.getProducto().getNombre() != null) {
            return det.getProducto().getNombre();
        }
        return "ITEM";
    }

    private String safe(String... values) {
        for (String val : values) {
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        return "";
    }

    private String resolveLocalAnexo(EmisorProperties emisor) {
        if (emisor == null) {
            return "0000";
        }
        String value = emisor.getLocalAnexo();
        if (value == null || value.isBlank()) {
            return "0000";
        }
        return value.trim();
    }

    private LocalDate resolveIssueDate(NotaDebito nota) {
        LocalDateTime issueDateTime = nota != null ? nota.getFechaEmision() : null;
        if (issueDateTime != null) {
            return issueDateTime.toLocalDate();
        }
        return LocalDate.now();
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

    private static final class IgvUblInfo {
        private final String category;
        private final String reasonCode;
        private final boolean gravado;
        private final String schemeId;
        private final String schemeName;
        private final String schemeCode;

        private IgvUblInfo(String category, String reasonCode, boolean gravado,
                String schemeId, String schemeName, String schemeCode) {
            this.category = category;
            this.reasonCode = reasonCode;
            this.gravado = gravado;
            this.schemeId = schemeId;
            this.schemeName = schemeName;
            this.schemeCode = schemeCode;
        }

        private static IgvUblInfo gravado() {
            return new IgvUblInfo("S", "10", true, "1000", "IGV", "VAT");
        }

        private static IgvUblInfo exonerado() {
            return new IgvUblInfo("E", "20", false, "9997", "EXO", "VAT");
        }

        private static IgvUblInfo inafecto() {
            return new IgvUblInfo("O", "30", false, "9998", "INA", "FRE");
        }
    }
}
