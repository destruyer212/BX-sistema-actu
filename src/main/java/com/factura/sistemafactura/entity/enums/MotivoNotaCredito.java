package com.factura.sistemafactura.entity.enums;

import java.util.Arrays;
import java.util.Optional;

public enum MotivoNotaCredito {
    ANULACION_OPERACION("01", "Anulación de la operación"),
    ANULACION_RUC("02", "Anulación por error en el RUC"),
    CORRECCION_DESCRIPCION("03", "Corrección por error en la descripción"),
    DESCUENTO_GLOBAL("04", "Descuento global"),
    DESCUENTO_ITEM("05", "Descuento por ítem"),
    DEVOLUCION_TOTAL("06", "Devolución total"),
    DEVOLUCION_ITEM("07", "Devolución por ítem"),
    BONIFICACION("08", "Notificacion"),
    DISMINUCION_VALOR("09", "Disminución en el valor"),
    OTROS_CONCEPTOS("10", "Otros conceptos");

    private final String codigo;
    private final String descripcion;

    MotivoNotaCredito(String codigo, String descripcion) {
        this.codigo = codigo;
        this.descripcion = descripcion;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public static Optional<MotivoNotaCredito> fromCodigo(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String normalized = codigo.trim();
        return Arrays.stream(values())
                .filter(item -> item.codigo.equals(normalized))
                .findFirst();
    }
}
