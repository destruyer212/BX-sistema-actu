package com.factura.sistemafactura.service;

import com.factura.sistemafactura.entity.enums.FormaAjuste;
import com.factura.sistemafactura.entity.enums.TipoAjusteNotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import com.factura.sistemafactura.service.facturacion.NotaPedidoService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class NotaPedidoServiceCalculoTest {

    @Test
    void calculaCasoABasico() throws Exception {
        NotaPedidoService service = newService();
        NotaPedido nota = notaConDetalle("100.00", 1);

        recalcularNota(service, nota);

        NotaPedidoDetalle det = nota.getDetalles().get(0);
        assertBigDecimalEquals("84.75", det.getSubtotalItem());
        assertBigDecimalEquals("15.25", det.getIgvItem());
        assertBigDecimalEquals("100.00", det.getTotalItem());
        assertBigDecimalEquals("100.00", nota.getTotal());
        assertItemCierra(det);
        assertSumaDetalleIgualCabecera(nota);
    }

    @Test
    void calculaCasoAQtyMayor() throws Exception {
        NotaPedidoService service = newService();
        NotaPedido nota = notaConDetalle("50.00", 14);

        recalcularNota(service, nota);

        NotaPedidoDetalle det = nota.getDetalles().get(0);
        assertBigDecimalEquals("593.22", det.getSubtotalItem());
        assertBigDecimalEquals("106.78", det.getIgvItem());
        assertBigDecimalEquals("700.00", det.getTotalItem());
        assertBigDecimalEquals("700.00", nota.getTotal());
        assertItemCierra(det);
        assertSumaDetalleIgualCabecera(nota);
    }

    @Test
    void calculaCasoAAlto() throws Exception {
        NotaPedidoService service = newService();
        NotaPedido nota = notaConDetalle("1000.00", 3);

        recalcularNota(service, nota);

        NotaPedidoDetalle det = nota.getDetalles().get(0);
        assertBigDecimalEquals("2542.37", det.getSubtotalItem());
        assertBigDecimalEquals("457.63", det.getIgvItem());
        assertBigDecimalEquals("3000.00", det.getTotalItem());
        assertBigDecimalEquals("3000.00", nota.getTotal());
        assertItemCierra(det);
        assertSumaDetalleIgualCabecera(nota);
    }

    @Test
    void ajusteGlobalMontoProrrateo() throws Exception {
        NotaPedidoService service = newService();
        NotaPedido nota = notaConDetalle("90.00", 10);
        nota.setAjusteTipo(TipoAjusteNotaPedido.DESCUENTO);
        nota.setAjusteForma(FormaAjuste.MONTO);
        nota.setAjusteValor(new BigDecimal("45.00"));

        recalcularNota(service, nota);

        NotaPedidoDetalle det = nota.getDetalles().get(0);
        assertTrue(det.getPrecioUnitarioFinal().compareTo(BigDecimal.ZERO) > 0,
                "precio_unitario_final debe ser mayor a cero");
        assertBigDecimalEquals("85.50", det.getPrecioUnitarioFinal());
        assertBigDecimalEquals("855.00", det.getTotalItem());
        assertBigDecimalEquals("855.00", nota.getTotal());
        assertItemCierra(det);
        assertSumaDetalleIgualCabecera(nota);
    }

    @Test
    void cabeceraIgualDetalles() throws Exception {
        NotaPedidoService service = newService();
        NotaPedido nota = new NotaPedido();
        NotaPedidoDetalle det1 = detalle("100.00", 1);
        NotaPedidoDetalle det2 = detalle("50.00", 2);
        det1.setNotaPedido(nota);
        det2.setNotaPedido(nota);
        nota.setDetalles(new ArrayList<>(List.of(det1, det2)));

        recalcularNota(service, nota);

        assertSumaDetalleIgualCabecera(nota);
        nota.getDetalles().forEach(this::assertItemCierra);
    }

    private NotaPedidoService newService() {
        return new NotaPedidoService(
                null, null, null, null, null, null, null, null, null, null, null, null, null,
                mock(ApplicationEventPublisher.class));
    }

    private void recalcularNota(NotaPedidoService service, NotaPedido nota) throws Exception {
        Method metodo = NotaPedidoService.class
                .getDeclaredMethod("recalcularNotaPedidoConAjuste", NotaPedido.class, List.class);
        metodo.setAccessible(true);
        metodo.invoke(service, nota, nota.getDetalles());
    }

    private NotaPedido notaConDetalle(String precioUnitario, int cantidad) {
        NotaPedido nota = new NotaPedido();
        NotaPedidoDetalle det = detalle(precioUnitario, cantidad);
        det.setNotaPedido(nota);
        nota.setDetalles(new ArrayList<>(List.of(det)));
        return nota;
    }

    private NotaPedidoDetalle detalle(String precioUnitario, int cantidad) {
        NotaPedidoDetalle det = new NotaPedidoDetalle();
        det.setPrecioUnitario(new BigDecimal(precioUnitario));
        det.setCantidad(cantidad);
        return det;
    }

    private void assertItemCierra(NotaPedidoDetalle det) {
        BigDecimal subtotal = det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO;
        BigDecimal igv = det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO;
        BigDecimal total = det.getTotalItem() != null ? det.getTotalItem() : BigDecimal.ZERO;
        assertTrue(subtotal.add(igv).compareTo(total) == 0,
                "subtotal + igv debe ser igual a total_item");
    }

    private void assertSumaDetalleIgualCabecera(NotaPedido nota) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal igv = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (NotaPedidoDetalle det : nota.getDetalles()) {
            subtotal = subtotal.add(det.getSubtotalItem() != null ? det.getSubtotalItem() : BigDecimal.ZERO);
            igv = igv.add(det.getIgvItem() != null ? det.getIgvItem() : BigDecimal.ZERO);
            total = total.add(det.getTotalItem() != null ? det.getTotalItem() : BigDecimal.ZERO);
        }
        assertTrue(total.setScale(2).compareTo(nota.getTotal().setScale(2)) == 0,
                "sum(total_item) debe igualar nota.total");
        assertTrue(subtotal.setScale(2).compareTo(nota.getSubtotal().setScale(2)) == 0,
                "sum(subtotal_item) debe igualar nota.subtotal");
        assertTrue(igv.setScale(2).compareTo(nota.getIgv().setScale(2)) == 0,
                "sum(igv_item) debe igualar nota.igv");
    }

    private void assertBigDecimalEquals(String esperado, BigDecimal actual) {
        BigDecimal exp = new BigDecimal(esperado).setScale(2);
        BigDecimal act = actual == null ? BigDecimal.ZERO : actual.setScale(2);
        assertTrue(exp.compareTo(act) == 0, "Esperado " + exp + " pero fue " + act);
    }
}
