package com.factura.sistemafactura.integrations.nubefact.dto;

/**
 * Respuesta de Nubefact al enviar un comprobante.
 */
public class NubefactFacturaResponse {
    private boolean errors; // indica si la respuesta es error
    private String codigo; // codigo error
    private String mensaje; // mensaje error
    private String descripcion; // descripcion error
    private String hash; // hash CPE
    private String enlace; // enlace principal
    private String enlace_pdf; // PDF
    private String enlace_xml; // XML
    private String cadena_para_codigo_qr; // QR
    private String codigo_hash; // hash corto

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

    // Devuelve el hash CPE.
    public String getHash() {
        return hash;
    }

    // Asigna el hash CPE.
    public void setHash(String hash) {
        this.hash = hash;
    }

    // Devuelve el enlace principal del comprobante.
    public String getEnlace() {
        return enlace;
    }

    // Asigna el enlace principal del comprobante.
    public void setEnlace(String enlace) {
        this.enlace = enlace;
    }

    // Devuelve el enlace al PDF.
    public String getEnlace_pdf() {
        return enlace_pdf;
    }

    // Asigna el enlace al PDF.
    public void setEnlace_pdf(String enlace_pdf) {
        this.enlace_pdf = enlace_pdf;
    }

    // Devuelve el enlace al XML.
    public String getEnlace_xml() {
        return enlace_xml;
    }

    // Asigna el enlace al XML.
    public void setEnlace_xml(String enlace_xml) {
        this.enlace_xml = enlace_xml;
    }

    // Devuelve la cadena para QR.
    public String getCadena_para_codigo_qr() {
        return cadena_para_codigo_qr;
    }

    // Asigna la cadena para QR.
    public void setCadena_para_codigo_qr(String cadena_para_codigo_qr) {
        this.cadena_para_codigo_qr = cadena_para_codigo_qr;
    }

    // Devuelve el hash corto.
    public String getCodigo_hash() {
        return codigo_hash;
    }

    // Asigna el hash corto.
    public void setCodigo_hash(String codigo_hash) {
        this.codigo_hash = codigo_hash;
    }
}
