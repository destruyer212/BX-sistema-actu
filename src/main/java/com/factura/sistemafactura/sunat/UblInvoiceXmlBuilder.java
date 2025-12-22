package com.factura.sistemafactura.sunat;

import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.sunat.AddressInfo;
import com.factura.sistemafactura.sunat.EmisorProperties;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UblInvoiceXmlBuilder {

    private static final Logger log = LoggerFactory.getLogger(UblInvoiceXmlBuilder.class);

    private static final String NS_INVOICE = "urn:oasis:names:specification:ubl:schema:xsd:Invoice-2";
    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";

    public String buildInvoiceXml(ComprobanteVenta comp, EmisorProperties emisor, AddressInfo receptorAddress) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element invoice = doc.createElementNS(NS_INVOICE, "Invoice");
            invoice.setAttribute("xmlns:cac", NS_CAC);
            invoice.setAttribute("xmlns:cbc", NS_CBC);
            doc.appendChild(invoice);

            appendText(doc, invoice, NS_CBC, "UBLVersionID", "2.1");
            appendText(doc, invoice, NS_CBC, "CustomizationID", "2.0");
            appendText(doc, invoice, NS_CBC, "ID", comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo()));
            appendText(doc, invoice, NS_CBC, "IssueDate", resolveIssueDate(comp).toString());

            String tipoDoc = comp.getTipo().name().equals("FACTURA") ? "01" : "03";
            Element invoiceType = appendText(doc, invoice, NS_CBC, "InvoiceTypeCode", tipoDoc);
            invoiceType.setAttribute("listID", "0101");

            appendText(doc, invoice, NS_CBC, "DocumentCurrencyCode", "PEN");

            appendSignature(doc, invoice, emisor);
            appendSupplier(doc, invoice, emisor);
            appendCustomer(doc, invoice, comp, receptorAddress);
            appendPaymentTerms(doc, invoice, comp);
            appendTaxTotal(doc, invoice, comp.getIgv());
            appendLegalTotals(doc, invoice, comp.getSubtotal(), comp.getTotal());
            appendLines(doc, invoice, comp);

            return serialize(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo construir XML UBL", ex);
        }
    }

    private void appendSignature(Document doc, Element invoice, EmisorProperties emisor) {
        Element signature = doc.createElementNS(NS_CAC, "cac:Signature");
        invoice.appendChild(signature);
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

    private void appendSupplier(Document doc, Element invoice, EmisorProperties emisor) {
        Element supplier = doc.createElementNS(NS_CAC, "cac:AccountingSupplierParty");
        invoice.appendChild(supplier);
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

        if (emisor.getDireccion() != null) {
            Element address = doc.createElementNS(NS_CAC, "cac:RegistrationAddress");
            legal.appendChild(address);
            appendText(doc, address, NS_CBC, "ID", safe(emisor.getUbigeo(), "150101"));
            appendText(doc, address, NS_CBC, "StreetName", emisor.getDireccion());
            appendText(doc, address, NS_CBC, "CityName", safe(emisor.getProvincia(), "LIMA"));
            appendText(doc, address, NS_CBC, "CountrySubentity", safe(emisor.getDepartamento(), "LIMA"));
            appendText(doc, address, NS_CBC, "District", safe(emisor.getDistrito(), "LIMA"));
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", safe(emisor.getPais(), "PE"));
        }
    }

    private void appendCustomer(Document doc, Element invoice, ComprobanteVenta comp, AddressInfo addressInfo) {
        Element customer = doc.createElementNS(NS_CAC, "cac:AccountingCustomerParty");
        invoice.appendChild(customer);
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

    private void appendTaxTotal(Document doc, Element invoice, BigDecimal igv) {
        Element taxTotal = doc.createElementNS(NS_CAC, "cac:TaxTotal");
        invoice.appendChild(taxTotal);
        Element taxAmount = appendText(doc, taxTotal, NS_CBC, "TaxAmount", formatAmount(igv));
        taxAmount.setAttribute("currencyID", "PEN");
        Element subtotal = doc.createElementNS(NS_CAC, "cac:TaxSubtotal");
        taxTotal.appendChild(subtotal);
        Element taxAmountLine = appendText(doc, subtotal, NS_CBC, "TaxAmount", formatAmount(igv));
        taxAmountLine.setAttribute("currencyID", "PEN");
        Element taxCategory = doc.createElementNS(NS_CAC, "cac:TaxCategory");
        subtotal.appendChild(taxCategory);
        Element taxScheme = doc.createElementNS(NS_CAC, "cac:TaxScheme");
        taxCategory.appendChild(taxScheme);
        appendText(doc, taxScheme, NS_CBC, "ID", "1000");
        appendText(doc, taxScheme, NS_CBC, "Name", "IGV");
        appendText(doc, taxScheme, NS_CBC, "TaxTypeCode", "VAT");
    }

    private void appendLegalTotals(Document doc, Element invoice, BigDecimal subtotal, BigDecimal total) {
        Element legal = doc.createElementNS(NS_CAC, "cac:LegalMonetaryTotal");
        invoice.appendChild(legal);
        Element lineExt = appendText(doc, legal, NS_CBC, "LineExtensionAmount", formatAmount(subtotal));
        lineExt.setAttribute("currencyID", "PEN");
        Element taxInc = appendText(doc, legal, NS_CBC, "TaxInclusiveAmount", formatAmount(total));
        taxInc.setAttribute("currencyID", "PEN");
        Element payable = appendText(doc, legal, NS_CBC, "PayableAmount", formatAmount(total));
        payable.setAttribute("currencyID", "PEN");
    }

    private void appendPaymentTerms(Document doc, Element invoice, ComprobanteVenta comp) {
        FormaPagoComprobante formaPago = comp.getFormaPago();
        if (formaPago == null) {
            return;
        }
        if (formaPago == FormaPagoComprobante.CONTADO) {
            Element terms = doc.createElementNS(NS_CAC, "cac:PaymentTerms");
            invoice.appendChild(terms);
            appendText(doc, terms, NS_CBC, "ID", "FormaPago");
            appendText(doc, terms, NS_CBC, "PaymentMeansID", "Contado");
            log.info("[SUNAT] XML generado con PaymentTerms (CONTADO)");
            log.info("[SUNAT] Total de cuotas enviadas: 0");
            return;
        }
        if (formaPago != FormaPagoComprobante.CREDITO) {
            return;
        }

        List<Installment> installments = buildInstallments(comp);

        Element header = doc.createElementNS(NS_CAC, "cac:PaymentTerms");
        invoice.appendChild(header);
        appendText(doc, header, NS_CBC, "ID", "FormaPago");
        appendText(doc, header, NS_CBC, "PaymentMeansID", "Credito");
        Element creditAmount = appendText(doc, header, NS_CBC, "Amount", formatAmount(comp.getTotal()));
        creditAmount.setAttribute("currencyID", "PEN");

        log.info("[SUNAT] XML generado con PaymentTerms (CREDITO)");
        for (Installment installment : installments) {
            Element terms = doc.createElementNS(NS_CAC, "cac:PaymentTerms");
            invoice.appendChild(terms);
            appendText(doc, terms, NS_CBC, "ID", "FormaPago");
            appendText(doc, terms, NS_CBC, "PaymentMeansID", installment.code);
            Element amount = appendText(doc, terms, NS_CBC, "Amount", formatAmount(installment.amount));
            amount.setAttribute("currencyID", "PEN");
            appendText(doc, terms, NS_CBC, "PaymentDueDate", installment.dueDate.toString());

            log.info("[SUNAT][{}] Fecha={} Monto={}", installment.code, installment.dueDate, formatAmount(installment.amount));
        }
        log.info("[SUNAT] Total de cuotas enviadas: {}", installments.size());
    }

    private void appendLines(Document doc, Element invoice, ComprobanteVenta comp) {
        int line = 1;
        if (comp.getDetalles() == null) {
            return;
        }
        for (ComprobanteVentaDetalle det : comp.getDetalles()) {
            Element lineEl = doc.createElementNS(NS_CAC, "cac:InvoiceLine");
            invoice.appendChild(lineEl);
            appendText(doc, lineEl, NS_CBC, "ID", String.valueOf(line++));
            Element qty = appendText(doc, lineEl, NS_CBC, "InvoicedQuantity", String.valueOf(det.getCantidad()));
            qty.setAttribute("unitCode", "NIU");
            BigDecimal lineSubtotal = det.getTotal();
            BigDecimal igvLinea = lineSubtotal.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
            Element lineExt = appendText(doc, lineEl, NS_CBC, "LineExtensionAmount", formatAmount(lineSubtotal));
            lineExt.setAttribute("currencyID", "PEN");

            Element pricing = doc.createElementNS(NS_CAC, "cac:PricingReference");
            lineEl.appendChild(pricing);
            Element alt = doc.createElementNS(NS_CAC, "cac:AlternativeConditionPrice");
            pricing.appendChild(alt);
            Element priceAmount = appendText(doc, alt, NS_CBC, "PriceAmount", formatAmount(det.getPrecioUnitario()));
            priceAmount.setAttribute("currencyID", "PEN");
            appendText(doc, alt, NS_CBC, "PriceTypeCode", "01");

            Element taxTotal = doc.createElementNS(NS_CAC, "cac:TaxTotal");
            lineEl.appendChild(taxTotal);
            Element taxAmount = appendText(doc, taxTotal, NS_CBC, "TaxAmount", formatAmount(igvLinea));
            taxAmount.setAttribute("currencyID", "PEN");
            Element taxSubtotal = doc.createElementNS(NS_CAC, "cac:TaxSubtotal");
            taxTotal.appendChild(taxSubtotal);
            Element taxAmountSub = appendText(doc, taxSubtotal, NS_CBC, "TaxAmount", formatAmount(igvLinea));
            taxAmountSub.setAttribute("currencyID", "PEN");
            Element taxCategory = doc.createElementNS(NS_CAC, "cac:TaxCategory");
            taxSubtotal.appendChild(taxCategory);
            appendText(doc, taxCategory, NS_CBC, "Percent", "18.00");
            Element taxScheme = doc.createElementNS(NS_CAC, "cac:TaxScheme");
            taxCategory.appendChild(taxScheme);
            appendText(doc, taxScheme, NS_CBC, "ID", "1000");
            appendText(doc, taxScheme, NS_CBC, "Name", "IGV");
            appendText(doc, taxScheme, NS_CBC, "TaxTypeCode", "VAT");

            Element item = doc.createElementNS(NS_CAC, "cac:Item");
            lineEl.appendChild(item);
            appendText(doc, item, NS_CBC, "Description", det.getProducto() != null ? det.getProducto().getNombre() : "ITEM");

            Element price = doc.createElementNS(NS_CAC, "cac:Price");
            lineEl.appendChild(price);
            Element priceAmt = appendText(doc, price, NS_CBC, "PriceAmount", formatAmount(det.getPrecioUnitario()));
            priceAmt.setAttribute("currencyID", "PEN");
        }
    }

    private Element appendText(Document doc, Element parent, String ns, String localName, String value) {
        Element el = doc.createElementNS(ns, "cbc:" + localName);
        el.setTextContent(value == null ? "" : value);
        parent.appendChild(el);
        return el;
    }

    private String formatAmount(BigDecimal val) {
        if (val == null) {
            return "0.00";
        }
        return val.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safe(String... values) {
        for (String val : values) {
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        return "";
    }

    private LocalDate resolveIssueDate(ComprobanteVenta comp) {
        LocalDateTime issueDateTime = comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision();
        if (issueDateTime != null) {
            return issueDateTime.toLocalDate();
        }
        return LocalDate.now();
    }

    private List<Installment> buildInstallments(ComprobanteVenta comp) {
        int count = comp.getCuotas() != null ? comp.getCuotas() : 0;
        int daysBetween = comp.getFrecuenciaDias() != null ? comp.getFrecuenciaDias() : 0;
        LocalDate firstDueDate = comp.getFechaVencimiento();
        BigDecimal total = comp.getTotal() != null ? comp.getTotal() : BigDecimal.ZERO;

        List<Installment> installments = new ArrayList<>();
        if (count <= 0 || firstDueDate == null) {
            return installments;
        }

        BigDecimal base = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 1; i <= count; i++) {
            BigDecimal amount = (i == count) ? total.subtract(sum) : base;
            sum = sum.add(amount);
            LocalDate dueDate = i == 1 ? firstDueDate : firstDueDate.plusDays((long) daysBetween * (i - 1));
            installments.add(new Installment(String.format("Cuota%03d", i), dueDate, amount));
        }
        return installments;
    }

    private static final class Installment {
        private final String code;
        private final LocalDate dueDate;
        private final BigDecimal amount;

        private Installment(String code, LocalDate dueDate, BigDecimal amount) {
            this.code = code;
            this.dueDate = dueDate;
            this.amount = amount;
        }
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
