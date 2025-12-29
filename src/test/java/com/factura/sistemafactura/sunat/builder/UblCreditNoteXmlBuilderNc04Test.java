package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UblCreditNoteXmlBuilderNc04Test {

    @Test
    void generaXmlNc04ConMontoDescuentoCorrecto() {
        EmisorProperties emisor = new EmisorProperties();
        emisor.setRuc("20600099999");
        emisor.setRazonSocial("EMISOR TEST");
        emisor.setUbigeo("150101");
        emisor.setDireccion("AV TEST 123");
        emisor.setProvincia("LIMA");
        emisor.setDepartamento("LIMA");
        emisor.setDistrito("LIMA");
        emisor.setPais("PE");

        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSerie("F001");
        comp.setCorrelativo(123);
        comp.setNumero("F001-00000123");
        comp.setReceptorNumDoc("20123456789");
        comp.setReceptorTipoDoc("6");
        comp.setReceptorNombre("CLIENTE TEST");

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setDescripcion("DESCUENTO GLOBAL");
        det.setCantidad(1);
        det.setPrecioUnitario(new BigDecimal("100.00"));
        det.setSubtotalItem(new BigDecimal("84.75"));
        det.setIgvItem(new BigDecimal("15.25"));
        det.setTotalItem(new BigDecimal("100.00"));
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(true);
        det.setTotal(new BigDecimal("84.75"));

        NotaCredito nota = new NotaCredito();
        nota.setMotivoCodigo("04");
        nota.setMotivoDescripcion("Descuento global");
        nota.setSerie("FC01");
        nota.setCorrelativo(1);
        nota.setFechaEmision(LocalDateTime.of(2024, 1, 1, 0, 0));
        nota.setSubtotal(new BigDecimal("84.75"));
        nota.setIgv(new BigDecimal("15.25"));
        nota.setTotal(new BigDecimal("100.00"));
        nota.setComprobanteVenta(comp);
        nota.setDetalles(List.of(det));

        AddressInfo address = new AddressInfo("AV TEST 123", "150101", "LIMA", "LIMA", "LIMA", "PE");
        UblCreditNoteXmlBuilder builder = new UblCreditNoteXmlBuilder(emisor);

        String xml = builder.buildCreditNoteXml(nota, address);

        assertTrue(xml.contains("<cbc:ResponseCode>04</cbc:ResponseCode>"));
        assertTrue(xml.contains("<cbc:DocumentTypeCode>01</cbc:DocumentTypeCode>"));
        assertTrue(xml.contains("<cbc:Description>DESCUENTO GLOBAL</cbc:Description>"));
        assertTrue(xml.contains("<cbc:LineExtensionAmount currencyID=\"PEN\">84.75</cbc:LineExtensionAmount>"));
        assertTrue(xml.contains("<cac:AlternativeConditionPrice><cbc:PriceAmount currencyID=\"PEN\">100.00</cbc:PriceAmount>"));
        assertTrue(xml.contains("<cac:Price><cbc:PriceAmount currencyID=\"PEN\">84.75</cbc:PriceAmount>"));
        assertTrue(xml.contains("<cbc:TaxAmount currencyID=\"PEN\">15.25</cbc:TaxAmount>"));
        assertTrue(xml.contains("<cbc:PayableAmount currencyID=\"PEN\">100.00</cbc:PayableAmount>"));
        assertFalse(xml.contains("SellersItemIdentification"));
    }
}
