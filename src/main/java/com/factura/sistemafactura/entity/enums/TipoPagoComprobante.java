package com.factura.sistemafactura.entity.enums;

public enum TipoPagoComprobante {
    EFECTIVO,
    TRANSFERENCIA,
    YAPE,
    PLIN,
    DEPOSITO,
    ABONOS,
    LETRAS,
    CUOTAS;

    public static boolean esAbonos(TipoPagoComprobante tipoPago) {
        return tipoPago == ABONOS || tipoPago == LETRAS || tipoPago == CUOTAS;
    }

    public static TipoPagoComprobante normalizarRequest(TipoPagoComprobante tipoPago) {
        if (tipoPago == null) {
            return null;
        }
        return tipoPago == CUOTAS ? ABONOS : tipoPago;
    }

    public static String normalizarNombre(TipoPagoComprobante tipoPago) {
        if (tipoPago == null) {
            return null;
        }
        return tipoPago == CUOTAS ? ABONOS.name() : tipoPago.name();
    }
}
