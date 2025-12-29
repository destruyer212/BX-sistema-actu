package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UblCreditNoteXmlBuilderNc03Test {

    @Test
    void generaXmlNc03ConTotalesCeroYDescripcion() {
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

        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto");
        producto.setCodigoInventario("P-001");
        producto.setTipoIgv(TipoIgv.GRAVADO);
        producto.setAfectoIgv(true);

        NotaCreditoDetalle det = new NotaCreditoDetalle();
        det.setProducto(producto);
        det.setDescripcion("Descripcion corregida");
        det.setCantidad(2);
        det.setPrecioUnitario(new BigDecimal("50.00"));
        det.setSubtotalItem(BigDecimal.ZERO);
        det.setIgvItem(BigDecimal.ZERO);
        det.setTotalItem(BigDecimal.ZERO);
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(BigDecimal.ZERO);

        NotaCredito nota = new NotaCredito();
        nota.setMotivoCodigo("03");
        nota.setMotivoDescripcion("Correccion descripcion");
        nota.setSerie("FC01");
        nota.setCorrelativo(1);
        nota.setFechaEmision(LocalDateTime.of(2024, 1, 1, 0, 0));
        nota.setSubtotal(BigDecimal.ZERO);
        nota.setIgv(BigDecimal.ZERO);
        nota.setTotal(BigDecimal.ZERO);
        nota.setComprobanteVenta(comp);
        nota.setDetalles(List.of(det));

        AddressInfo address = new AddressInfo("AV TEST 123", "150101", "LIMA", "LIMA", "LIMA", "PE");
        UblCreditNoteXmlBuilder builder = new UblCreditNoteXmlBuilder(emisor);

        String xml = builder.buildCreditNoteXml(nota, address);

        assertTrue(xml.contains("<cbc:ResponseCode>03</cbc:ResponseCode>"));
        assertTrue(xml.contains("<cbc:DocumentTypeCode>01</cbc:DocumentTypeCode>"));
        assertTrue(xml.contains("<cbc:Description>Descripcion corregida</cbc:Description>"));
        assertTrue(xml.contains("<cac:SellersItemIdentification>"));
        assertTrue(xml.contains("<cbc:ID>P-001</cbc:ID>"));
        assertTrue(xml.contains("<cbc:PayableAmount currencyID=\"PEN\">0.00</cbc:PayableAmount>"));
    }
}
