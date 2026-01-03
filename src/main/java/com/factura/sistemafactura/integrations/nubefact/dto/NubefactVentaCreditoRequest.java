package com.factura.sistemafactura.integrations.nubefact.dto;

import java.math.BigDecimal;

/**
 * DTO de cuota para venta al credito en Nubefact.
 */
public class NubefactVentaCreditoRequest {

    private Integer cuota; // numero de cuota
    private String fecha_de_pago; // dd-MM-yyyy
    private BigDecimal importe; // monto cuota

    // Devuelve el numero de cuota.
    public Integer getCuota() {
        return cuota;
    }

    // Asigna el numero de cuota.
    public void setCuota(Integer cuota) {
        this.cuota = cuota;
    }

    // Devuelve la fecha de pago de la cuota.
    public String getFecha_de_pago() {
        return fecha_de_pago;
    }

    // Asigna la fecha de pago de la cuota.
    public void setFecha_de_pago(String fecha_de_pago) {
        this.fecha_de_pago = fecha_de_pago;
    }

    // Devuelve el importe de la cuota.
    public BigDecimal getImporte() {
        return importe;
    }

    // Asigna el importe de la cuota.
    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }
}
