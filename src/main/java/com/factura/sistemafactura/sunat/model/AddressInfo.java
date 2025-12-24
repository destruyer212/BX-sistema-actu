package com.factura.sistemafactura.sunat.model;

public class AddressInfo {

    private final String direccion;
    private final String ubigeo;
    private final String distritoNombre;
    private final String provinciaNombre;
    private final String departamentoNombre;
    private final String pais;

    public AddressInfo(String direccion, String ubigeo, String distritoNombre,
                       String provinciaNombre, String departamentoNombre, String pais) {
        this.direccion = direccion;
        this.ubigeo = ubigeo;
        this.distritoNombre = distritoNombre;
        this.provinciaNombre = provinciaNombre;
        this.departamentoNombre = departamentoNombre;
        this.pais = pais;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getUbigeo() {
        return ubigeo;
    }

    public String getDistritoNombre() {
        return distritoNombre;
    }

    public String getProvinciaNombre() {
        return provinciaNombre;
    }

    public String getDepartamentoNombre() {
        return departamentoNombre;
    }

    public String getPais() {
        return pais;
    }
}
