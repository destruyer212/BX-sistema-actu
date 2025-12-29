package com.factura.sistemafactura.dto.facturacion.deudas;

import com.fasterxml.jackson.annotation.JsonAlias;
import java.math.BigDecimal;
import java.time.LocalDate;

public class GenerarDeudaRequest {

    @JsonAlias("cuotas")
    private Integer nroCuotas;
    @JsonAlias("diasEntreCuotas")
    private Integer frecuenciaDias;
    private LocalDate fechaPrimerVencimiento;
    private BigDecimal montoCuota;
    private String tipoDeuda;
    private String origenDeuda;
    private Boolean confirmOverride;

    public Integer getNroCuotas() {
        return nroCuotas;
    }

    public void setNroCuotas(Integer nroCuotas) {
        this.nroCuotas = nroCuotas;
    }

    public Integer getFrecuenciaDias() {
        return frecuenciaDias;
    }

    public void setFrecuenciaDias(Integer frecuenciaDias) {
        this.frecuenciaDias = frecuenciaDias;
    }

    public LocalDate getFechaPrimerVencimiento() {
        return fechaPrimerVencimiento;
    }

    public void setFechaPrimerVencimiento(LocalDate fechaPrimerVencimiento) {
        this.fechaPrimerVencimiento = fechaPrimerVencimiento;
    }

    public BigDecimal getMontoCuota() {
        return montoCuota;
    }

    public void setMontoCuota(BigDecimal montoCuota) {
        this.montoCuota = montoCuota;
    }

    public String getTipoDeuda() {
        return tipoDeuda;
    }

    public void setTipoDeuda(String tipoDeuda) {
        this.tipoDeuda = tipoDeuda;
    }

    public String getOrigenDeuda() {
        return origenDeuda;
    }

    public void setOrigenDeuda(String origenDeuda) {
        this.origenDeuda = origenDeuda;
    }

    public Boolean getConfirmOverride() {
        return confirmOverride;
    }

    public void setConfirmOverride(Boolean confirmOverride) {
        this.confirmOverride = confirmOverride;
    }
}
