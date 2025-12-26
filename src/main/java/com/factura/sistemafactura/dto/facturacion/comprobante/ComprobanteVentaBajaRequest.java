package com.factura.sistemafactura.dto.facturacion.comprobante;

import javax.validation.constraints.Size;

public class ComprobanteVentaBajaRequest {
    @Size(max = 255)
    private String motivo;
    @Size(max = 10)
    private String codigo;

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }
}
