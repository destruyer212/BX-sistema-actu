package com.factura.sistemafactura.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "emisor")
public class EmisorProperties {
    private String ruc;
    private String razonSocial;
    private String direccion;
    private String ubigeo;
    private String departamento;
    private String provincia;
    private String distrito;
    private String pais;
    private String localAnexo;
    private String correo;
    private String celular;
    private String cuentasPagoTexto;
    private String cuentasPagoTexto2;
    private String cuentasPagoTexto3;

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getUbigeo() {
        return ubigeo;
    }

    public void setUbigeo(String ubigeo) {
        this.ubigeo = ubigeo;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getDistrito() {
        return distrito;
    }

    public void setDistrito(String distrito) {
        this.distrito = distrito;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public String getLocalAnexo() {
        return localAnexo;
    }

    public void setLocalAnexo(String localAnexo) {
        this.localAnexo = localAnexo;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getCelular() {
        return celular;
    }

    public void setCelular(String celular) {
        this.celular = celular;
    }

    public String getCuentasPagoTexto() {
        return cuentasPagoTexto;
    }

    public void setCuentasPagoTexto(String cuentasPagoTexto) {
        this.cuentasPagoTexto = cuentasPagoTexto;
    }

    public String getCuentasPagoTexto2() {
        return cuentasPagoTexto2;
    }

    public void setCuentasPagoTexto2(String cuentasPagoTexto2) {
        this.cuentasPagoTexto2 = cuentasPagoTexto2;
    }

    public String getCuentasPagoTexto3() {
        return cuentasPagoTexto3;
    }

    public void setCuentasPagoTexto3(String cuentasPagoTexto3) {
        this.cuentasPagoTexto3 = cuentasPagoTexto3;
    }
}
