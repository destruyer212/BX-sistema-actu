package com.factura.sistemafactura.entity.enums;

/**
 * Representa las opciones de sexo admitidas en el módulo de clientes.
 */
public enum Sexo {
    M, F, O;

    public static Sexo from(String input) {
        if (input == null) {
            return null;
        }
        String valor = input.trim();
        if (valor.isEmpty()) {
            return null;
        }
        for (Sexo sexo : values()) {
            if (sexo.name().equalsIgnoreCase(valor)) {
                return sexo;
            }
        }
        return null;
    }
}
