package com.factura.sistemafactura.exception.business;

import java.util.Collections;
import java.util.Map;

public class ValidationException extends RuntimeException {
    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super("Validación fallida");
        this.errors = errors == null ? Collections.emptyMap() : errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
