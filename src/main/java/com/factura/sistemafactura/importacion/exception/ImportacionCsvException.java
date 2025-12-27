package com.factura.sistemafactura.importacion.exception;

import com.factura.sistemafactura.importacion.dto.ImportacionErrorCodigo;

public class ImportacionCsvException extends RuntimeException {

    private final ImportacionErrorCodigo codigo;
    private final String campo;

    public ImportacionCsvException(ImportacionErrorCodigo codigo, String campo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
        this.campo = campo;
    }

    public ImportacionErrorCodigo getCodigo() {
        return codigo;
    }

    public String getCampo() {
        return campo;
    }
}
