package com.factura.sistemafactura.sunat.builder;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UblInvoiceXmlBuilderSellersItemIdentificationTest {

    @Test
    void incluyeSellersItemIdentificationCuandoHayCodigoInventario() {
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
        producto.setNombre("Producto");
        producto.setCodigoInventario("P-001");
        producto.setTipoIgv(TipoIgv.GRAVADO);
        producto.setAfectoIgv(true);

        ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
        det.setProducto(producto);
        det.setCantidad(2);
        det.setPrecioUnitario(new BigDecimal("50.00"));
        det.setSubtotalItem(new BigDecimal("100.00"));
        det.setIgvItem(new BigDecimal("18.00"));
        det.setTotalItem(new BigDecimal("118.00"));
        det.setIgvPorcentaje(new BigDecimal("18.00"));
        det.setPrecioIncluyeIgv(false);
        det.setTotal(new BigDecimal("100.00"));

        ComprobanteVenta comp = new ComprobanteVenta();
        comp.setTipo(TipoComprobanteVenta.FACTURA);
        comp.setSerie("F001");
        comp.setCorrelativo(123);
        comp.setNumero("F001-00000123");
        comp.setReceptorNumDoc("20123456789");
        comp.setReceptorTipoDoc("6");
        comp.setReceptorNombre("CLIENTE TEST");
        comp.setSubtotal(new BigDecimal("100.00"));
        comp.setIgv(new BigDecimal("18.00"));
        comp.setTotal(new BigDecimal("118.00"));
        comp.setDetalles(List.of(det));

        UblInvoiceXmlBuilder builder = new UblInvoiceXmlBuilder(emisor);
        String xml = builder.buildInvoiceXml(comp, null);

        assertTrue(xml.contains("<cac:SellersItemIdentification>"));
        assertTrue(xml.contains("<cbc:ID>P-001</cbc:ID>"));
    }
}
