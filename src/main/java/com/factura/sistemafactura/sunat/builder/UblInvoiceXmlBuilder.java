package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import com.factura.sistemafactura.config.properties.EmisorProperties;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UblInvoiceXmlBuilder {

    private static final Logger log = LoggerFactory.getLogger(UblInvoiceXmlBuilder.class);

    private static final String NS_INVOICE = "urn:oasis:names:specification:ubl:schema:xsd:Invoice-2";
    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    private static final String NS_EXT = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
    private static final String NS_SAC = "urn:sunat:names:specification:ubl:peru:schema:xsd:SunatAggregateComponents-1";
    private static final String NS_DS = "http://www.w3.org/2000/09/xmldsig#";
    private static final BigDecimal IGV_FACTOR = new BigDecimal("1.18");
    private static final BigDecimal IGV_RATE = new BigDecimal("0.18");

    private final EmisorProperties emisorProperties;

    public UblInvoiceXmlBuilder(EmisorProperties emisorProperties) {
        this.emisorProperties = emisorProperties;
    }

    public String buildInvoiceXml(ComprobanteVenta comp, AddressInfo receptorAddress) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element invoice = doc.createElementNS(NS_INVOICE, "Invoice");
            invoice.setAttribute("xmlns:cac", NS_CAC);
            invoice.setAttribute("xmlns:cbc", NS_CBC);
            invoice.setAttribute("xmlns:ext", NS_EXT);
            invoice.setAttribute("xmlns:sac", NS_SAC);
            invoice.setAttribute("xmlns:ds", NS_DS);
            doc.appendChild(invoice);

            Element additionalContent = appendExtensions(doc, invoice);

            appendText(doc, invoice, NS_CBC, "UBLVersionID", "2.1");
            appendText(doc, invoice, NS_CBC, "CustomizationID", "2.0");
            appendText(doc, invoice, NS_CBC, "ID", comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo()));
            appendText(doc, invoice, NS_CBC, "IssueDate", resolveIssueDate(comp).toString());

            String tipoDoc = comp.getTipo().name().equals("FACTURA") ? "01" : "03";
            Element invoiceType = appendText(doc, invoice, NS_CBC, "InvoiceTypeCode", tipoDoc);
            invoiceType.setAttribute("listID", "0101");

            appendText(doc, invoice, NS_CBC, "DocumentCurrencyCode", "PEN");
            appendText(doc, invoice, NS_CBC, "LineCountNumeric", String.valueOf(countLines(comp)));

            appendAdditionalInformation(doc, additionalContent, comp);
            appendSignature(doc, invoice, emisorProperties);
            appendSupplier(doc, invoice, emisorProperties);
            appendCustomer(doc, invoice, comp, receptorAddress);
            appendPaymentTerms(doc, invoice, comp);
            appendTaxTotal(doc, invoice, comp);
            appendLegalTotals(doc, invoice, comp.getSubtotal(), comp.getTotal());
            appendLines(doc, invoice, comp);

            return serialize(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo construir XML UBL", ex);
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

    private void appendAdditionalInformation(Document doc, Element content, ComprobanteVenta comp) {
        if (content == null) {
            return;
        }
        Element info = doc.createElementNS(NS_SAC, "sac:AdditionalInformation");
        content.appendChild(info);

        Element total = doc.createElementNS(NS_SAC, "sac:AdditionalMonetaryTotal");
        info.appendChild(total);
        appendText(doc, total, NS_CBC, "ID", "1001");
        Element amount = appendText(doc, total, NS_CBC, "PayableAmount", formatAmount(resolveLineExtensionTotal(comp)));
        amount.setAttribute("currencyID", "PEN");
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

    private void appendTaxTotal(Document doc, Element invoice, ComprobanteVenta comp) {
        BigDecimal igv = comp.getIgv() != null ? comp.getIgv() : BigDecimal.ZERO;
        IgvUblInfo info = resolveIgvInfo(comp);
        String porcentaje = resolveIgvPercent(comp, info);
        Element taxTotal = doc.createElementNS(NS_CAC, "cac:TaxTotal");
        invoice.appendChild(taxTotal);
        Element taxAmount = appendText(doc, taxTotal, NS_CBC, "TaxAmount", formatAmount(igv));
        taxAmount.setAttribute("currencyID", "PEN");
        Element subtotal = doc.createElementNS(NS_CAC, "cac:TaxSubtotal");
        taxTotal.appendChild(subtotal);
        Element taxableAmount = appendText(doc, subtotal, NS_CBC, "TaxableAmount", formatAmount(resolveLineExtensionTotal(comp)));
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
            IgvUblInfo info = resolveIgvInfo(det);
            Element lineEl = doc.createElementNS(NS_CAC, "cac:InvoiceLine");
            invoice.appendChild(lineEl);
            appendText(doc, lineEl, NS_CBC, "ID", String.valueOf(line++));
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            Element qty = appendText(doc, lineEl, NS_CBC, "InvoicedQuantity", String.valueOf(cantidad));
            qty.setAttribute("unitCode", "NIU");
            BigDecimal lineSubtotal = resolveLineExtension(det, info);
            BigDecimal valorUnitario = resolveValorUnitario(lineSubtotal, cantidad);
            BigDecimal unitarioConIgv = resolveUnitarioConIgv(valorUnitario, info.gravado);
            BigDecimal igvLinea = info.gravado
                    ? lineSubtotal.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            Element lineExt = appendText(doc, lineEl, NS_CBC, "LineExtensionAmount", formatAmount(lineSubtotal));
            lineExt.setAttribute("currencyID", "PEN");

            Element pricing = doc.createElementNS(NS_CAC, "cac:PricingReference");
            lineEl.appendChild(pricing);
            Element alt = doc.createElementNS(NS_CAC, "cac:AlternativeConditionPrice");
            pricing.appendChild(alt);
            Element priceAmount = appendText(doc, alt, NS_CBC, "PriceAmount", formatAmount(unitarioConIgv));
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
            appendText(doc, taxCategory, NS_CBC, "Percent", resolveIgvPercent(det, info));
            appendText(doc, taxCategory, NS_CBC, "TaxExemptionReasonCode", info.reasonCode);
            Element taxScheme = doc.createElementNS(NS_CAC, "cac:TaxScheme");
            taxCategory.appendChild(taxScheme);
            appendText(doc, taxScheme, NS_CBC, "ID", "1000");
            appendText(doc, taxScheme, NS_CBC, "Name", "IGV");
            appendText(doc, taxScheme, NS_CBC, "TaxTypeCode", "VAT");

            Element item = doc.createElementNS(NS_CAC, "cac:Item");
            lineEl.appendChild(item);
            appendText(doc, item, NS_CBC, "Description", det.getProducto() != null ? det.getProducto().getNombre() : "ITEM");
            appendSellersItemIdentification(doc, item, det);

            Element price = doc.createElementNS(NS_CAC, "cac:Price");
            lineEl.appendChild(price);
            Element priceAmt = appendText(doc, price, NS_CBC, "PriceAmount", formatAmount(valorUnitario));
            priceAmt.setAttribute("currencyID", "PEN");
        }
    }

    private BigDecimal resolveLineExtension(ComprobanteVentaDetalle det, IgvUblInfo info) {
        if (det == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (det.getSubtotalItem() != null) {
            return det.getSubtotalItem();
        }
        BigDecimal totalItem = det.getTotalItem();
        if (totalItem == null) {
            BigDecimal unit = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            int qty = det.getCantidad() != null ? det.getCantidad() : 0;
            totalItem = unit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
        }
        if (info.gravado) {
            return totalItem.divide(IGV_FACTOR, 2, RoundingMode.HALF_UP);
        }
        return totalItem;
    }

    private BigDecimal resolveValorUnitario(BigDecimal lineSubtotal, int cantidad) {
        if (cantidad <= 0) {
            return BigDecimal.ZERO;
        }
        if (lineSubtotal == null) {
            return BigDecimal.ZERO;
        }
        return lineSubtotal.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveUnitarioConIgv(BigDecimal valorUnitario, boolean gravado) {
        if (valorUnitario == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal factor = gravado ? IGV_FACTOR : BigDecimal.ONE;
        return valorUnitario.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveLineExtensionTotal(ComprobanteVenta comp) {
        if (comp == null) {
            return BigDecimal.ZERO;
        }
        if (comp.getSubtotal() != null) {
            return comp.getSubtotal();
        }
        BigDecimal total = BigDecimal.ZERO;
        if (comp.getDetalles() == null) {
            return total;
        }
        for (ComprobanteVentaDetalle det : comp.getDetalles()) {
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

    private int countLines(ComprobanteVenta comp) {
        if (comp == null || comp.getDetalles() == null) {
            return 0;
        }
        return comp.getDetalles().size();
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

    private IgvUblInfo resolveIgvInfo(ComprobanteVenta comp) {
        if (comp == null || comp.getDetalles() == null || comp.getDetalles().isEmpty()) {
            return IgvUblInfo.gravado();
        }
        IgvUblInfo base = null;
        boolean mezcla = false;
        Map<String, Integer> conteo = new LinkedHashMap<>();
        for (ComprobanteVentaDetalle det : comp.getDetalles()) {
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
            // TODO: generar multiples TaxSubtotals en el header por tipo_igv cuando haya mezcla de items.
            if (isDevProfile()) {
                log.warn("[SUNAT][UBL] Mezcla de tipo_igv en comprobanteId={} conteo={}",
                        comp.getId(), conteo);
            }
            return IgvUblInfo.gravado();
        }
        return base != null ? base : IgvUblInfo.gravado();
    }

    private String resolveIgvPercent(ComprobanteVenta comp, IgvUblInfo info) {
        if (comp != null && comp.getDetalles() != null) {
            for (ComprobanteVentaDetalle det : comp.getDetalles()) {
                if (det != null && det.getIgvPorcentaje() != null) {
                    return formatAmount(det.getIgvPorcentaje());
                }
            }
        }
        return info.gravado ? "18.00" : "0.00";
    }

    private String resolveIgvPercent(ComprobanteVentaDetalle det, IgvUblInfo info) {
        if (det != null && det.getIgvPorcentaje() != null) {
            return formatAmount(det.getIgvPorcentaje());
        }
        return info.gravado ? "18.00" : "0.00";
    }

    private IgvUblInfo resolveIgvInfo(ComprobanteVentaDetalle det) {
        if (det == null || det.getProducto() == null) {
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

    private static final class IgvUblInfo {
        private final String category;
        private final String reasonCode;
        private final boolean gravado;

        private IgvUblInfo(String category, String reasonCode, boolean gravado) {
            this.category = category;
            this.reasonCode = reasonCode;
            this.gravado = gravado;
        }

        private static IgvUblInfo gravado() {
            return new IgvUblInfo("S", "10", true);
        }

        private static IgvUblInfo exonerado() {
            return new IgvUblInfo("E", "20", false);
        }

        private static IgvUblInfo inafecto() {
            return new IgvUblInfo("O", "30", false);
        }
    }

    private boolean isDevProfile() {
        String profiles = System.getProperty("spring.profiles.active");
        if (profiles == null || profiles.isBlank()) {
            profiles = System.getenv("SPRING_PROFILES_ACTIVE");
        }
        if (profiles == null) {
            return false;
        }
        String lower = profiles.toLowerCase();
        return lower.contains("dev") || lower.contains("local");
    }

    private void appendSellersItemIdentification(Document doc, Element item, ComprobanteVentaDetalle det) {
        if (doc == null || item == null || det == null || det.getProducto() == null) {
            return;
        }
        String codigo = det.getProducto().getCodigoInventario();
        if (codigo == null) {
            return;
        }
        String trimmed = codigo.trim();
        if (trimmed.isBlank()) {
            return;
        }
        Element sellers = doc.createElementNS(NS_CAC, "cac:SellersItemIdentification");
        item.appendChild(sellers);
        appendText(doc, sellers, NS_CBC, "ID", trimmed);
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
