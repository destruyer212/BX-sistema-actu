package com.factura.sistemafactura.sunat.util;

import com.factura.sistemafactura.dto.sunat.SunatUblView;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

public class UblInvoiceXmlParser {

    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";

    public SunatUblView parse(String xml) {
        if (xml == null || xml.isBlank()) {
            return null;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            return parse(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo leer XML UBL", ex);
        }
    }

    public SunatUblView parse(Document doc) {
        if (doc == null) {
            return null;
        }
        Element invoice = doc.getDocumentElement();
        SunatUblView view = new SunatUblView();

        SunatUblView.Header header = new SunatUblView.Header();
        header.setInvoiceTypeCode(text(invoice, NS_CBC, "InvoiceTypeCode"));
        header.setId(text(invoice, NS_CBC, "ID"));
        header.setIssueDate(text(invoice, NS_CBC, "IssueDate"));
        header.setIssueTime(text(invoice, NS_CBC, "IssueTime"));
        header.setCurrency(text(invoice, NS_CBC, "DocumentCurrencyCode"));
        header.setSupplier(parseParty(invoice, "AccountingSupplierParty"));
        header.setCustomer(parseParty(invoice, "AccountingCustomerParty"));
        view.setHeader(header);

        view.setTotals(parseTotals(invoice));
        view.setPaymentTerms(parsePaymentTerms(invoice));
        view.setItems(parseItems(invoice));
        return view;
    }

    private SunatUblView.Party parseParty(Element invoice, String localName) {
        Element root = first(invoice, NS_CAC, localName);
        if (root == null) {
            return null;
        }
        Element party = first(root, NS_CAC, "Party");
        if (party == null) {
            return null;
        }
        SunatUblView.Party result = new SunatUblView.Party();
        Element partyId = first(party, NS_CAC, "PartyIdentification");
        Element id = partyId != null ? first(partyId, NS_CBC, "ID") : null;
        if (id != null) {
            result.setDocNumber(text(id));
            String scheme = id.getAttribute("schemeID");
            result.setDocType(scheme != null && !scheme.isBlank() ? scheme : null);
        }

        Element legal = first(party, NS_CAC, "PartyLegalEntity");
        if (legal != null) {
            result.setName(text(legal, NS_CBC, "RegistrationName"));
            Element address = first(legal, NS_CAC, "RegistrationAddress");
            if (address != null) {
                SunatUblView.Address addr = new SunatUblView.Address();
                addr.setUbigeo(text(address, NS_CBC, "ID"));
                addr.setStreet(text(address, NS_CBC, "StreetName"));
                addr.setCity(text(address, NS_CBC, "CityName"));
                addr.setRegion(text(address, NS_CBC, "CountrySubentity"));
                addr.setDistrict(text(address, NS_CBC, "District"));
                Element country = first(address, NS_CAC, "Country");
                addr.setCountry(country != null ? text(country, NS_CBC, "IdentificationCode") : null);
                result.setAddress(addr);
            }
        }
        return result;
    }

    private SunatUblView.Totals parseTotals(Element invoice) {
        SunatUblView.Totals totals = new SunatUblView.Totals();
        Element legal = first(invoice, NS_CAC, "LegalMonetaryTotal");
        totals.setLineExtensionAmount(text(legal, NS_CBC, "LineExtensionAmount"));
        totals.setPayableAmount(text(legal, NS_CBC, "PayableAmount"));
        Element taxTotal = first(invoice, NS_CAC, "TaxTotal");
        totals.setTaxAmount(text(taxTotal, NS_CBC, "TaxAmount"));
        return totals;
    }

    private List<SunatUblView.PaymentTerm> parsePaymentTerms(Element invoice) {
        List<SunatUblView.PaymentTerm> terms = new ArrayList<>();
        if (invoice == null) {
            return terms;
        }
        NodeList nodes = invoice.getElementsByTagNameNS(NS_CAC, "PaymentTerms");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element termEl = (Element) nodes.item(i);
            SunatUblView.PaymentTerm term = new SunatUblView.PaymentTerm();
            term.setId(text(termEl, NS_CBC, "ID"));
            term.setPaymentMeansId(text(termEl, NS_CBC, "PaymentMeansID"));
            term.setAmount(text(termEl, NS_CBC, "Amount"));
            term.setDueDate(text(termEl, NS_CBC, "PaymentDueDate"));
            terms.add(term);
        }
        return terms;
    }

    private List<SunatUblView.Item> parseItems(Element invoice) {
        List<SunatUblView.Item> items = new ArrayList<>();
        if (invoice == null) {
            return items;
        }
        NodeList lines = invoice.getElementsByTagNameNS(NS_CAC, "InvoiceLine");
        for (int i = 0; i < lines.getLength(); i++) {
            Element line = (Element) lines.item(i);
            SunatUblView.Item item = new SunatUblView.Item();
            item.setLineId(text(line, NS_CBC, "ID"));
            item.setQuantity(text(line, NS_CBC, "InvoicedQuantity"));
            item.setLineExtensionAmount(text(line, NS_CBC, "LineExtensionAmount"));
            Element taxTotal = first(line, NS_CAC, "TaxTotal");
            item.setTaxAmount(text(taxTotal, NS_CBC, "TaxAmount"));
            Element itemEl = first(line, NS_CAC, "Item");
            item.setDescription(text(itemEl, NS_CBC, "Description"));
            item.setItemId(resolveItemId(itemEl));
            items.add(item);
        }
        return items;
    }

    private Element first(Element parent, String ns, String localName) {
        if (parent == null) {
            return null;
        }
        NodeList nodes = parent.getElementsByTagNameNS(ns, localName);
        if (nodes == null || nodes.getLength() == 0) {
            return null;
        }
        return (Element) nodes.item(0);
    }

    private String text(Element parent, String ns, String localName) {
        Element el = first(parent, ns, localName);
        return text(el);
    }

    private String text(Element el) {
        if (el == null) {
            return null;
        }
        String value = el.getTextContent();
        return value != null ? value.trim() : null;
    }

    private String resolveItemId(Element itemEl) {
        if (itemEl == null) {
            return null;
        }
        Element sellers = first(itemEl, NS_CAC, "SellersItemIdentification");
        String sellerId = sellers != null ? text(sellers, NS_CBC, "ID") : null;
        if (sellerId != null && !sellerId.isBlank()) {
            return sellerId;
        }
        Element standard = first(itemEl, NS_CAC, "StandardItemIdentification");
        String standardId = standard != null ? text(standard, NS_CBC, "ID") : null;
        if (standardId != null && !standardId.isBlank()) {
            return standardId;
        }
        return null;
    }
}
