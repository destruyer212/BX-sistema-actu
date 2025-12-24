package com.factura.sistemafactura.dto.catalogos;

public class CuentaBancariaResponse {

    private Long bancoId;
    private String bancoNombre;
    private String numeroCuenta;
    private String numeroCci;

    public Long getBancoId() {
        return bancoId;
    }

    public void setBancoId(Long bancoId) {
        this.bancoId = bancoId;
    }

    public String getBancoNombre() {
        return bancoNombre;
    }

    public void setBancoNombre(String bancoNombre) {
        this.bancoNombre = bancoNombre;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public void setNumeroCuenta(String numeroCuenta) {
        this.numeroCuenta = numeroCuenta;
    }

    public String getNumeroCci() {
        return numeroCci;
    }

    public void setNumeroCci(String numeroCci) {
        this.numeroCci = numeroCci;
    }

}
