package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UblCreditNoteXmlBuilderNc05Test {

    @Test
    void generaXmlNc05ConPreciosPorItem() {
        EmisorProperties emisor = new EmisorProperties();
        emisor.setRuc("20600099999");
        emisor.setRazonSocial("EMISOR TEST");
        emisor.setUbigeo("150101");
        emisor.setDireccion("AV TEST 123");
        emisor.setProvincia("LIMA");
        emisor.setDepartamento("LIMA");
        emisor.setDistrito("LIMA");
        emisor.setPais("PE");

        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto A");
        producto.setCodigoInventario("P-001");
        producto.setTipoIgv(TipoIgv.GRAVADO);
        producto.setAfectoIgv(true);

        ComprobanteVentaDetalle detVenta = new ComprobanteVentaDetalle();
        detVenta.setProducto(producto);
        detVenta.setCantidad(2);
        detVenta.setPrecioUnitario(new BigDecimal("50.00"));
        detVenta.setSubtotalItem(new BigDecimal("100.00"));
        detVenta.setIgvItem(new BigDecimal("18.00"));
        detVenta.setTotalItem(new BigDecimal("118.00"));
        detVenta.setIgvPorcentaje(new BigDecimal("18.00"));
        detVenta.setPrecioIncluyeIgv(false);
        detVenta.setTotal(new BigDecimal("100.00"));

        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSerie("F001");
        comp.setCorrelativo(123);
        comp.setNumero("F001-00000123");
        comp.setReceptorNumDoc("20123456789");
        comp.setReceptorTipoDoc("6");
        comp.setReceptorNombre("CLIENTE TEST");
        comp.setDetalles(List.of(detVenta));

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(producto);
        det.setDescripcion("Producto A");
        det.setCantidad(2);
        det.setPrecioUnitario(new BigDecimal("7.63"));
        det.setSubtotalItem(new BigDecimal("15.25"));
        det.setIgvItem(new BigDecimal("2.75"));
        det.setTotalItem(new BigDecimal("18.00"));
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(new BigDecimal("18.00"));

        NotaCredito nota = new NotaCredito();
        nota.setMotivoCodigo("05");
        nota.setMotivoDescripcion("Descuento por item");
        nota.setSerie("FC01");
        nota.setCorrelativo(1);
        nota.setFechaEmision(LocalDateTime.of(2024, 1, 1, 0, 0));
        nota.setSubtotal(new BigDecimal("15.25"));
        nota.setIgv(new BigDecimal("2.75"));
        nota.setTotal(new BigDecimal("18.00"));
        nota.setComprobanteVenta(comp);
        nota.setDetalles(List.of(det));

        AddressInfo address = new AddressInfo("AV TEST 123", "150101", "LIMA", "LIMA", "LIMA", "PE");
        UblCreditNoteXmlBuilder builder = new UblCreditNoteXmlBuilder(emisor);

        String xml = builder.buildCreditNoteXml(nota, address);

        assertTrue(xml.contains("<cbc:ResponseCode>05</cbc:ResponseCode>"));
        assertTrue(xml.contains("<cbc:DocumentTypeCode>01</cbc:DocumentTypeCode>"));
        assertTrue(xml.contains("<cbc:LineExtensionAmount currencyID=\"PEN\">15.25</cbc:LineExtensionAmount>"));
        assertTrue(xml.contains("<cbc:TaxAmount currencyID=\"PEN\">2.75</cbc:TaxAmount>"));
        assertTrue(xml.contains("<cac:AlternativeConditionPrice><cbc:PriceAmount currencyID=\"PEN\">118.00</cbc:PriceAmount>"));
        assertTrue(xml.contains("<cac:Price><cbc:PriceAmount currencyID=\"PEN\">7.63</cbc:PriceAmount>"));
        assertTrue(xml.contains("<cac:SellersItemIdentification>"));
        assertTrue(xml.contains("<cbc:ID>P-001</cbc:ID>"));
    }
}
