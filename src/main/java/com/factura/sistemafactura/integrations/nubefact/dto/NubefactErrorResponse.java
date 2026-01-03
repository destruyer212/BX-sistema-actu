package com.factura.sistemafactura.integrations.nubefact.dto;

/**
 * Respuesta de error estandar de Nubefact.
 */
public class NubefactErrorResponse {
    private boolean errors; // indicador error
    private String codigo; // codigo error
    private String mensaje; // mensaje error
    private String descripcion; // descripcion error

    // Indica si la respuesta contiene error.
    public boolean isErrors() {
        return errors;
    }

    // Asigna el indicador de error.
    public void setErrors(boolean errors) {
        this.errors = errors;
    }

    // Devuelve el codigo de error.
    public String getCodigo() {
        return codigo;
    }

    // Asigna el codigo de error.
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    // Devuelve el mensaje de error.
    public String getMensaje() {
        return mensaje;
    }

    // Asigna el mensaje de error.
    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    // Devuelve la descripcion del error.
    public String getDescripcion() {
        return descripcion;
    }

    // Asigna la descripcion del error.
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
