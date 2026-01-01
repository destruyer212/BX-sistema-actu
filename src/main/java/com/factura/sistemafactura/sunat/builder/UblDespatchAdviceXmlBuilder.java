package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.guias.GuiaRemision;
import com.factura.sistemafactura.entity.guias.GuiaRemisionDetalle;
import com.factura.sistemafactura.entity.enums.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionMotivoTraslado;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class UblDespatchAdviceXmlBuilder {

    private static final String NS_DESPATCH = "urn:oasis:names:specification:ubl:schema:xsd:DespatchAdvice-2";
    private static final String NS_CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String NS_CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    private static final String NS_EXT = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
    private static final String NS_SAC = "urn:sunat:names:specification:ubl:peru:schema:xsd:SunatAggregateComponents-1";
    private static final String NS_DS = "http://www.w3.org/2000/09/xmldsig#";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final String TRANSPORTE_PUBLICO = "01";
    private static final String TRANSPORTE_PRIVADO = "02";

    private final EmisorProperties emisorProperties;
    private final boolean includeAdditionalReferences;
    private final String customizationId;

    public UblDespatchAdviceXmlBuilder(EmisorProperties emisorProperties,
            boolean includeAdditionalReferences,
            String customizationId) {
        this.emisorProperties = emisorProperties;
        this.includeAdditionalReferences = includeAdditionalReferences;
        this.customizationId = (customizationId == null || customizationId.isBlank())
                ? "1.0"
                : customizationId.trim();
    }

    public String buildDespatchAdviceXml(GuiaRemision guia,
            AddressInfo partida,
            AddressInfo llegada,
            GreReference referencia,
            String tipoDocumento) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element root = doc.createElementNS(NS_DESPATCH, "DespatchAdvice");
            root.setAttribute("xmlns:cac", NS_CAC);
            root.setAttribute("xmlns:cbc", NS_CBC);
            root.setAttribute("xmlns:ext", NS_EXT);
            root.setAttribute("xmlns:sac", NS_SAC);
            root.setAttribute("xmlns:ds", NS_DS);
            doc.appendChild(root);

            appendExtensions(doc, root);

            appendText(doc, root, NS_CBC, "UBLVersionID", "2.1");
            appendText(doc, root, NS_CBC, "CustomizationID", customizationId);
            appendText(doc, root, NS_CBC, "ID", guia.getSerie() + "-" + String.format("%08d", guia.getCorrelativo()));
            appendText(doc, root, NS_CBC, "IssueDate", resolveIssueDate(guia).toString());
            appendText(doc, root, NS_CBC, "IssueTime", resolveIssueTime(guia));
            if (tipoDocumento != null && !tipoDocumento.isBlank()) {
                appendText(doc, root, NS_CBC, "DespatchAdviceTypeCode", tipoDocumento);
            }
            appendTextIfPresent(doc, root, NS_CBC, "Note", guia.getDescripcionMotivo());
            appendText(doc, root, NS_CBC, "LineCountNumeric", String.valueOf(countLines(guia)));

            if (includeAdditionalReferences) {
                appendReferencia(doc, root, referencia);
            }
            appendSignature(doc, root, emisorProperties);
            appendSupplier(doc, root, emisorProperties);
            appendCustomer(doc, root, guia.getCliente(), llegada);
            appendShipment(doc, root, guia, partida, llegada);
            appendLines(doc, root, guia.getDetalles(), resolveUnitCode(guia));

            return serialize(doc);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo construir XML GRE", ex);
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
        appendText(doc, signature, NS_CBC, "ID", emisor.getRuc());
        Element signatory = doc.createElementNS(NS_CAC, "cac:SignatoryParty");
        signature.appendChild(signatory);
        Element partyId = doc.createElementNS(NS_CAC, "cac:PartyIdentification");
        signatory.appendChild(partyId);
        Element id = appendText(doc, partyId, NS_CBC, "ID", emisor.getRuc());
        id.setAttribute("schemeID", "6");
        Element partyName = doc.createElementNS(NS_CAC, "cac:PartyName");
        signatory.appendChild(partyName);
        appendText(doc, partyName, NS_CBC, "Name", safe(emisor.getRazonSocial(), emisor.getRuc(), "EMISOR"));
        Element attachment = doc.createElementNS(NS_CAC, "cac:DigitalSignatureAttachment");
        signature.appendChild(attachment);
        Element external = doc.createElementNS(NS_CAC, "cac:ExternalReference");
        attachment.appendChild(external);
        appendText(doc, external, NS_CBC, "URI", "#SIGN");
    }

    private void appendSupplier(Document doc, Element root, EmisorProperties emisor) {
        Element supplier = doc.createElementNS(NS_CAC, "cac:DespatchSupplierParty");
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
        appendTextIfPresent(doc, address, NS_CBC, "AddressTypeCode", safe(emisor.getLocalAnexo(), "0000"));
        appendTextIfPresent(doc, address, NS_CBC, "StreetName", emisor.getDireccion());
        appendTextIfPresent(doc, address, NS_CBC, "CityName", emisor.getProvincia());
        appendTextIfPresent(doc, address, NS_CBC, "CountrySubentity", emisor.getDepartamento());
        appendTextIfPresent(doc, address, NS_CBC, "District", emisor.getDistrito());
        if (emisor.getPais() != null && !emisor.getPais().isBlank()) {
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", emisor.getPais());
        }
    }

    private void appendCustomer(Document doc, Element root, Cliente cliente, AddressInfo llegada) {
        if (cliente == null) {
            return;
        }
        Element customer = doc.createElementNS(NS_CAC, "cac:DeliveryCustomerParty");
        root.appendChild(customer);
        Element party = doc.createElementNS(NS_CAC, "cac:Party");
        customer.appendChild(party);
        Element partyId = doc.createElementNS(NS_CAC, "cac:PartyIdentification");
        party.appendChild(partyId);
        String tipoDoc = cliente.getTipoDocumento() != null ? cliente.getTipoDocumento().getCodigo() : "0";
        Element id = appendText(doc, partyId, NS_CBC, "ID", cliente.getNumeroDocumento());
        id.setAttribute("schemeID", tipoDoc);

        Element legal = doc.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        party.appendChild(legal);
        appendText(doc, legal, NS_CBC, "RegistrationName", resolveNombre(cliente));

        if (llegada != null) {
            Element address = doc.createElementNS(NS_CAC, "cac:RegistrationAddress");
            legal.appendChild(address);
            appendText(doc, address, NS_CBC, "ID", llegada.getUbigeo());
            appendText(doc, address, NS_CBC, "StreetName", llegada.getDireccion());
            appendText(doc, address, NS_CBC, "CityName", llegada.getProvinciaNombre());
            appendText(doc, address, NS_CBC, "CountrySubentity", llegada.getDepartamentoNombre());
            appendText(doc, address, NS_CBC, "District", llegada.getDistritoNombre());
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", llegada.getPais());
        }
    }

    private void appendReferencia(Document doc, Element root, GreReference referencia) {
        if (referencia == null || referencia.getNumero() == null || referencia.getTipoDocumento() == null) {
            return;
        }
        Element ref = doc.createElementNS(NS_CAC, "cac:AdditionalDocumentReference");
        root.appendChild(ref);
        appendText(doc, ref, NS_CBC, "ID", referencia.getNumero());
        appendText(doc, ref, NS_CBC, "DocumentTypeCode", referencia.getTipoDocumento());
        appendTextIfPresent(doc, ref, NS_CBC, "DocumentType", referencia.getDescripcion());
    }

    private void appendShipment(Document doc, Element root, GuiaRemision guia, AddressInfo partida,
            AddressInfo llegada) {
        Element shipment = doc.createElementNS(NS_CAC, "cac:Shipment");
        root.appendChild(shipment);
        appendText(doc, shipment, NS_CBC, "ID", "1");

        String motivo = resolveMotivoCode(guia.getMotivoTraslado());
        Element handlingCode = appendText(doc, shipment, NS_CBC, "HandlingCode", motivo);
        handlingCode.setAttribute("listID", "20");
        appendTextIfPresent(doc, shipment, NS_CBC, "HandlingInstructions", guia.getDescripcionMotivo());

        String unidad = guia.getUnidadMedida() != null ? guia.getUnidadMedida() : "KGM";
        Element grossWeight = appendText(doc, shipment, NS_CBC, "GrossWeightMeasure",
                formatAmount(guia.getPesoBrutoTotal()));
        grossWeight.setAttribute("unitCode", unidad);
        appendText(doc, shipment, NS_CBC, "SplitConsignmentIndicator", "false");

        Element stage = doc.createElementNS(NS_CAC, "cac:ShipmentStage");
        shipment.appendChild(stage);
        String modalidad = guia.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PUBLICA
                ? TRANSPORTE_PUBLICO
                : TRANSPORTE_PRIVADO;
        Element transportMode = appendText(doc, stage, NS_CBC, "TransportModeCode", modalidad);
        transportMode.setAttribute("listID", "18");
        if (guia.getFechaInicioTraslado() != null) {
            Element period = doc.createElementNS(NS_CAC, "cac:TransitPeriod");
            stage.appendChild(period);
            appendText(doc, period, NS_CBC, "StartDate", guia.getFechaInicioTraslado().toString());
        }

        if (guia.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PUBLICA) {
            appendCarrierParty(doc, stage, guia.getEmpresaTransporteRuc(), guia.getEmpresaTransporte());
        } else if (guia.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PRIVADA) {
            appendTransportMeans(doc, stage, guia.getPlacaVehiculo());
            appendDriver(doc, stage, guia.getConductor());
        }

        Element delivery = doc.createElementNS(NS_CAC, "cac:Delivery");
        shipment.appendChild(delivery);
        if (llegada != null) {
            Element address = doc.createElementNS(NS_CAC, "cac:DeliveryAddress");
            delivery.appendChild(address);
            appendText(doc, address, NS_CBC, "ID", llegada.getUbigeo());
            appendText(doc, address, NS_CBC, "StreetName", llegada.getDireccion());
            appendText(doc, address, NS_CBC, "CityName", llegada.getProvinciaNombre());
            appendText(doc, address, NS_CBC, "CountrySubentity", llegada.getDepartamentoNombre());
            appendText(doc, address, NS_CBC, "District", llegada.getDistritoNombre());
            Element country = doc.createElementNS(NS_CAC, "cac:Country");
            address.appendChild(country);
            appendText(doc, country, NS_CBC, "IdentificationCode", llegada.getPais());
        }

        appendOriginFromEmisor(doc, shipment);
    }

    private void appendOriginFromEmisor(Document doc, Element shipment) {
        if (emisorProperties == null) {
            return;
        }
        Element origin = doc.createElementNS(NS_CAC, "cac:OriginAddress");
        shipment.appendChild(origin);
        appendText(doc, origin, NS_CBC, "ID", emisorProperties.getUbigeo());
        appendText(doc, origin, NS_CBC, "StreetName", emisorProperties.getDireccion());
        appendText(doc, origin, NS_CBC, "CityName", emisorProperties.getProvincia());
        appendText(doc, origin, NS_CBC, "CountrySubentity", emisorProperties.getDepartamento());
        appendText(doc, origin, NS_CBC, "District", emisorProperties.getDistrito());
        Element country = doc.createElementNS(NS_CAC, "cac:Country");
        origin.appendChild(country);
        appendText(doc, country, NS_CBC, "IdentificationCode", emisorProperties.getPais());
    }

    private void appendCarrierParty(Document doc, Element stage, String ruc, String nombre) {
        if (ruc == null || ruc.isBlank()) {
            return;
        }
        Element carrier = doc.createElementNS(NS_CAC, "cac:CarrierParty");
        stage.appendChild(carrier);
        Element party = doc.createElementNS(NS_CAC, "cac:Party");
        carrier.appendChild(party);
        Element partyId = doc.createElementNS(NS_CAC, "cac:PartyIdentification");
        party.appendChild(partyId);
        Element id = appendText(doc, partyId, NS_CBC, "ID", ruc);
        id.setAttribute("schemeID", "6");
        Element legal = doc.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        party.appendChild(legal);
        appendText(doc, legal, NS_CBC, "RegistrationName", safe(nombre, ruc, "TRANSPORTISTA"));
    }

    private void appendTransportMeans(Document doc, Element stage, String placa) {
        if (placa == null || placa.isBlank()) {
            return;
        }
        Element transportMeans = doc.createElementNS(NS_CAC, "cac:TransportMeans");
        stage.appendChild(transportMeans);
        Element roadTransport = doc.createElementNS(NS_CAC, "cac:RoadTransport");
        transportMeans.appendChild(roadTransport);
        appendText(doc, roadTransport, NS_CBC, "LicensePlateID", placa);
    }

    private void appendDriver(Document doc, Element stage, Conductor conductor) {
        if (conductor == null) {
            return;
        }
        Element driver = doc.createElementNS(NS_CAC, "cac:DriverPerson");
        stage.appendChild(driver);
        String tipoDoc = conductor.getTipoDocumento() != null ? conductor.getTipoDocumento().getCodigo() : "0";
        Element id = appendText(doc, driver, NS_CBC, "ID", conductor.getNumeroDocumento());
        id.setAttribute("schemeID", tipoDoc);
        appendTextIfPresent(doc, driver, NS_CBC, "FirstName", conductor.getNombres());
        appendTextIfPresent(doc, driver, NS_CBC, "FamilyName", conductor.getApellidos());
    }

    private void appendLines(Document doc, Element root, List<GuiaRemisionDetalle> detalles, String unitCode) {
        if (detalles == null || detalles.isEmpty()) {
            return;
        }
        int idx = 1;
        String safeUnitCode = (unitCode == null || unitCode.isBlank()) ? "KGM" : unitCode;
        for (GuiaRemisionDetalle det : detalles) {
            Element line = doc.createElementNS(NS_CAC, "cac:DespatchLine");
            root.appendChild(line);
            String lineId = String.valueOf(idx++);
            appendText(doc, line, NS_CBC, "ID", lineId);
            Element qty = appendText(doc, line, NS_CBC, "DeliveredQuantity", formatAmount(det.getCantidad()));
            qty.setAttribute("unitCode", safeUnitCode);
            Element orderLineRef = doc.createElementNS(NS_CAC, "cac:OrderLineReference");
            line.appendChild(orderLineRef);
            appendText(doc, orderLineRef, NS_CBC, "LineID", lineId);
            Element item = doc.createElementNS(NS_CAC, "cac:Item");
            line.appendChild(item);
            if (det.getProducto() != null) {
                appendText(doc, item, NS_CBC, "Description", det.getProducto().getNombre());
                String sku = det.getProducto().getCodigoInventario();
                if (sku != null && !sku.isBlank()) {
                    Element sellers = doc.createElementNS(NS_CAC, "cac:SellersItemIdentification");
                    item.appendChild(sellers);
                    appendText(doc, sellers, NS_CBC, "ID", sku);
                }
            }
        }
    }

    private LocalDate resolveIssueDate(GuiaRemision guia) {
        if (guia.getFechaInicioTraslado() != null) {
            return guia.getFechaInicioTraslado();
        }
        return LocalDate.now();
    }

    private String resolveIssueTime(GuiaRemision guia) {
        LocalDate issueDate = resolveIssueDate(guia);
        LocalDateTime timestamp = null;
        if (guia != null) {
            if (guia.getSunatFechaEnvio() != null) {
                timestamp = guia.getSunatFechaEnvio();
            } else if (guia.getCreadoEn() != null) {
                timestamp = guia.getCreadoEn();
            }
        }
        LocalTime time = null;
        if (timestamp != null && issueDate != null && issueDate.equals(timestamp.toLocalDate())) {
            time = timestamp.toLocalTime();
        }
        if (time == null) {
            time = LocalTime.now();
        }
        return TIME_FORMATTER.format(time.truncatedTo(ChronoUnit.SECONDS));
    }

    private String resolveUnitCode(GuiaRemision guia) {
        if (guia == null || guia.getUnidadMedida() == null || guia.getUnidadMedida().isBlank()) {
            return "KGM";
        }
        return guia.getUnidadMedida().trim();
    }

    private String resolveMotivoCode(GuiaRemisionMotivoTraslado motivo) {
        if (motivo == null) {
            return "13";
        }
        switch (motivo) {
            case VENTA:
                return "01";
            case CONSIGNACION:
                return "09";
            case OTROS:
            default:
                return "13";
        }
    }

    private Element appendText(Document doc, Element parent, String ns, String name, String value) {
        Element el = doc.createElementNS(ns, "cbc:" + name);
        el.setTextContent(value != null ? value : "");
        parent.appendChild(el);
        return el;
    }

    private void appendTextIfPresent(Document doc, Element parent, String ns, String name, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        appendText(doc, parent, ns, name, value);
    }

    private String formatAmount(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private int countLines(GuiaRemision guia) {
        if (guia == null || guia.getDetalles() == null) {
            return 0;
        }
        return guia.getDetalles().size();
    }

    private String safe(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String resolveNombre(Cliente cliente) {
        if (cliente == null) {
            return "";
        }
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder sb = new StringBuilder();
        if (cliente.getNombres() != null) {
            sb.append(cliente.getNombres()).append(" ");
        }
        if (cliente.getApellidoPaterno() != null) {
            sb.append(cliente.getApellidoPaterno()).append(" ");
        }
        if (cliente.getApellidoMaterno() != null) {
            sb.append(cliente.getApellidoMaterno());
        }
        return sb.toString().trim();
    }

    private String serialize(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }

    public static class GreReference {
        private final String tipoDocumento;
        private final String numero;
        private final String descripcion;

        public GreReference(String tipoDocumento, String numero, String descripcion) {
            this.tipoDocumento = tipoDocumento;
            this.numero = numero;
            this.descripcion = descripcion;
        }

        public String getTipoDocumento() {
            return tipoDocumento;
        }

        public String getNumero() {
            return numero;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }
}
