package com.factura.sistemafactura.service;

import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ComprobanteVentaServiceCalculoTest {

    @Test
    void calculaTotalesPorItemYNoInflaTotal() throws Exception {
        ComprobanteVentaService service = new ComprobanteVentaService(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        Method metodo = ComprobanteVentaService.class
                .getDeclaredMethod("calcularTotalesDetalle", List.class);
        metodo.setAccessible(true);

        List<ComprobanteVentaDetalle> caso1 = List.of(detalle("100.00", 1));
        metodo.invoke(service, caso1);
        assertBigDecimalEquals("100.00", caso1.get(0).getTotalItem());
        assertBigDecimalEquals("84.75", caso1.get(0).getSubtotalItem());
        assertBigDecimalEquals("15.25", caso1.get(0).getIgvItem());
        assertNoIgvNegativo(caso1);
        assertItemCierra(caso1.get(0));

        List<ComprobanteVentaDetalle> caso2 = List.of(detalle("118.00", 2));
        metodo.invoke(service, caso2);
        assertBigDecimalEquals("236.00", caso2.get(0).getTotalItem());
        assertBigDecimalEquals("200.00", caso2.get(0).getSubtotalItem());
        assertBigDecimalEquals("36.00", caso2.get(0).getIgvItem());
        assertNoIgvNegativo(caso2);
        assertItemCierra(caso2.get(0));

        List<ComprobanteVentaDetalle> caso3 = new ArrayList<>();
        caso3.add(detalle("100.00", 1));
        caso3.add(detalle("100.00", 1));
        caso3.add(detalle("100.00", 1));
        metodo.invoke(service, caso3);
        BigDecimal totalComp = caso3.stream()
                .map(ComprobanteVentaDetalle::getTotalItem)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertBigDecimalEquals("300.00", totalComp);
        caso3.forEach(this::assertItemCierra);
        assertNoIgvNegativo(caso3);
    }

    @Test
    void ajustaDiferenciaSoloEnUltimoItem() throws Exception {
        ComprobanteVentaService service = new ComprobanteVentaService(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        Method metodo = ComprobanteVentaService.class
                .getDeclaredMethod("aplicarAjusteUltimoItem", ComprobanteVentaDetalle.class, BigDecimal.class);
        metodo.setAccessible(true);

        ComprobanteVentaDetalle primero = detalle("100.00", 1);
        primero.setSubtotalItem(new BigDecimal("84.75"));
        primero.setIgvItem(new BigDecimal("15.25"));
        primero.setTotalItem(new BigDecimal("100.00"));
        primero.setTotal(new BigDecimal("100.00"));

        ComprobanteVentaDetalle ultimo = detalle("100.00", 1);
        ultimo.setSubtotalItem(new BigDecimal("84.75"));
        ultimo.setIgvItem(new BigDecimal("15.25"));
        ultimo.setTotalItem(new BigDecimal("100.00"));
        ultimo.setTotal(new BigDecimal("100.00"));

        BigDecimal diff = new BigDecimal("0.02");
        BigDecimal aplicado = (BigDecimal) metodo.invoke(service, ultimo, diff);

        assertBigDecimalEquals("0.02", aplicado);
        assertBigDecimalEquals("15.27", ultimo.getIgvItem());
        assertBigDecimalEquals("100.02", ultimo.getTotalItem());
        assertBigDecimalEquals("100.02", ultimo.getTotal());
        assertBigDecimalEquals("15.25", primero.getIgvItem());
        assertBigDecimalEquals("100.00", primero.getTotalItem());

        assertItemCierra(ultimo);
        assertItemCierra(primero);
        assertNoIgvNegativo(List.of(primero, ultimo));
    }

    @Test
    void calculaExoneradoSinIgv() throws Exception {
        ComprobanteVentaService service = new ComprobanteVentaService(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        Method metodo = ComprobanteVentaService.class
                .getDeclaredMethod("calcularTotalesDetalle", List.class);
        metodo.setAccessible(true);

        Producto producto = new Producto();
        producto.setTipoIgv(TipoIgv.EXONERADO);
        producto.setAfectoIgv(Boolean.TRUE);

        ComprobanteVentaDetalle det = detalle("100.00", 1);
        det.setProducto(producto);

        metodo.invoke(service, List.of(det));

        assertBigDecimalEquals("100.00", det.getTotalItem());
        assertBigDecimalEquals("100.00", det.getSubtotalItem());
        assertBigDecimalEquals("0.00", det.getIgvItem());
        assertBigDecimalEquals("0.00", det.getIgvPorcentaje());
        assertItemCierra(det);
        assertNoIgvNegativo(List.of(det));
    }

    @Test
    void calculaInafectoSinIgv() throws Exception {
        ComprobanteVentaService service = new ComprobanteVentaService(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        Method metodo = ComprobanteVentaService.class
                .getDeclaredMethod("calcularTotalesDetalle", List.class);
        metodo.setAccessible(true);

        Producto producto = new Producto();
        producto.setTipoIgv(TipoIgv.INAFECTO);
        producto.setAfectoIgv(Boolean.FALSE);

        ComprobanteVentaDetalle det = detalle("100.00", 1);
        det.setProducto(producto);

        metodo.invoke(service, List.of(det));

        assertBigDecimalEquals("100.00", det.getTotalItem());
        assertBigDecimalEquals("100.00", det.getSubtotalItem());
        assertBigDecimalEquals("0.00", det.getIgvItem());
        assertBigDecimalEquals("0.00", det.getIgvPorcentaje());
        assertItemCierra(det);
        assertNoIgvNegativo(List.of(det));
    }

    @Test
    void afectoIgvCeroAnulaGravado() throws Exception {
        ComprobanteVentaService service = new ComprobanteVentaService(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        Method metodo = ComprobanteVentaService.class
                .getDeclaredMethod("calcularTotalesDetalle", List.class);
        metodo.setAccessible(true);

        Producto producto = new Producto();
        producto.setTipoIgv(TipoIgv.GRAVADO);
        producto.setAfectoIgv(Boolean.FALSE);

        ComprobanteVentaDetalle det = detalle("118.00", 1);
        det.setProducto(producto);

        metodo.invoke(service, List.of(det));

        assertBigDecimalEquals("118.00", det.getTotalItem());
        assertBigDecimalEquals("118.00", det.getSubtotalItem());
        assertBigDecimalEquals("0.00", det.getIgvItem());
        assertBigDecimalEquals("0.00", det.getIgvPorcentaje());
        assertItemCierra(det);
        assertNoIgvNegativo(List.of(det));
    }

    private ComprobanteVentaDetalle detalle(String precioUnitario, int cantidad) {
        ComprobanteVentaDetalle det = new ComprobanteVentaDetalle();
        det.setPrecioUnitario(new BigDecimal(precioUnitario));
        det.setCantidad(cantidad);
        return det;
    }

    private void assertItemCierra(ComprobanteVentaDetalle det) {
        BigDecimal subtotal = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
        BigDecimal igv = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
        BigDecimal total = det.getTotalItem() != null ? det.getTotalItem() : BigDecimal.ZERO;
        assertTrue(subtotal.add(igv).compareTo(total) == 0,
                "subtotal + igv debe ser igual a total_item");
    }

    private void assertNoIgvNegativo(List<ComprobanteVentaDetalle> detalles) {
        for (ComprobanteVentaDetalle det : detalles) {
            BigDecimal igv = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
            assertTrue(igv.compareTo(BigDecimal.ZERO) >= 0, "igv_item no debe ser negativo");
        }
    }

    private void assertBigDecimalEquals(String esperado, BigDecimal actual) {
        BigDecimal exp = new BigDecimal(esperado).setScale(2);
        BigDecimal act = actual == null ? BigDecimal.ZERO : actual.setScale(2);
        assertTrue(exp.compareTo(act) == 0, "Esperado " + exp + " pero fue " + act);
    }
}
