package com.factura.sistemafactura.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Compatibilidad para referencias legacy al paquete com.factura.sistemafactura.entity.
 */
@Deprecated
public enum EstadoRegistro {
    ACTIVO("Activo"),
    INACTIVO("Inactivo");

    private final String value;

    EstadoRegistro(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static EstadoRegistro from(String input) {
        if (input == null) {
            return null;
        }
        for (EstadoRegistro e : values()) {
            if (e.value.equalsIgnoreCase(input) || e.name().equalsIgnoreCase(input)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado inválido: " + input);
    }
}
