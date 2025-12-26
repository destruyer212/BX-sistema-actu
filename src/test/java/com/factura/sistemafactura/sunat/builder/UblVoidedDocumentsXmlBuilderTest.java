package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UblVoidedDocumentsXmlBuilderTest {

    @Test
    void xmlUsaNamespaceSunatPeru() {
        EmisorProperties emisor = new EmisorProperties();
        emisor.setRuc("20600099999");
        emisor.setRazonSocial("EMISOR TEST");

        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSerie("F001");
        comp.setCorrelativo(1);

        UblVoidedDocumentsXmlBuilder builder = new UblVoidedDocumentsXmlBuilder(emisor);
        String xml = builder.buildVoidedDocumentsXml(
                comp,
                "RA-20240101-001",
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 2),
                "Motivo de baja");

        assertTrue(xml.contains("urn:sunat:names:specification:ubl:peru:schema:xsd:VoidedDocuments-1"));
        assertTrue(xml.contains("<cbc:CustomizationID>1.0</cbc:CustomizationID>"));
        assertTrue(xml.contains("<cbc:CustomerAssignedAccountID>20600099999</cbc:CustomerAssignedAccountID>"));
        assertTrue(xml.contains("<cbc:AdditionalAccountID>6</cbc:AdditionalAccountID>"));
        assertTrue(xml.contains("<cbc:RegistrationName>EMISOR TEST</cbc:RegistrationName>"));
    }
}
