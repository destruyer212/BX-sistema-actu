package com.factura.sistemafactura.entity.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TipoPagoComprobanteTest {

    @Test
    void aceptaLetrasYAbonos() {
        assertDoesNotThrow(() -> TipoPagoComprobante.valueOf("LETRAS"));
        assertDoesNotThrow(() -> TipoPagoComprobante.valueOf("ABONOS"));
    }

    @Test
    void normalizaCuotasEnRespuesta() {
        assertEquals("ABONOS", TipoPagoComprobante.normalizarNombre(TipoPagoComprobante.CUOTAS));
        assertEquals("LETRAS", TipoPagoComprobante.normalizarNombre(TipoPagoComprobante.LETRAS));
    }

    @Test
    void normalizaCuotasEnRequest() {
        assertEquals(TipoPagoComprobante.ABONOS, TipoPagoComprobante.normalizarRequest(TipoPagoComprobante.CUOTAS));
        assertEquals(TipoPagoComprobante.LETRAS, TipoPagoComprobante.normalizarRequest(TipoPagoComprobante.LETRAS));
    }
}
