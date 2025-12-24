package com.factura.sistemafactura.dto.catalogos;

public class CuentaBancariaRequest {

    private Long bancoId;
    private String numeroCuenta;
    private String numeroCci;

    public Long getBancoId() {
        return bancoId;
    }

    public void setBancoId(Long bancoId) {
        this.bancoId = bancoId;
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
