package com.factura.sistemafactura.controller.pdf;

public enum PdfDocumentType {
    FACTURA,
    BOLETA,
    NOTA_PEDIDO;

    public static PdfDocumentType from(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Tipo no indicado");
        }
        String normalized = value.trim().toUpperCase();
        switch (normalized) {
            case "FACTURA":
                return FACTURA;
            case "BOLETA":
                return BOLETA;
            case "NOTA_PEDIDO":
            case "NOTA-PEDIDO":
            case "NOTAPEDIDO":
                return NOTA_PEDIDO;
            default:
                throw new IllegalArgumentException("Tipo no soportado");
        }
    }
}
