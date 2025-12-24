package com.factura.sistemafactura.entity.enums;

import java.util.Arrays;
import java.util.Optional;

public enum MotivoNotaDebito {
    INTERESES_MORA("01", "Intereses por mora"),
    AUMENTO_VALOR("02", "Aumento en el valor"),
    PENALIDADES("03", "Penalidades / otros conceptos");

    private final String codigo;
    private final String descripcion;

    MotivoNotaDebito(String codigo, String descripcion) {
        this.codigo = codigo;
        this.descripcion = descripcion;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public static Optional<MotivoNotaDebito> fromCodigo(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String normalized = codigo.trim();
        return Arrays.stream(values())
                .filter(item -> item.codigo.equals(normalized))
                .findFirst();
    }
}
