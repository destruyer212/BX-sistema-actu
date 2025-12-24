package com.factura.sistemafactura.dto.facturacion.pagos;

import java.math.BigDecimal;

public class ComprobantePagoDetalleResponse {

    private Long cuotaId;
    private Integer nroCuota;
    private BigDecimal montoAplicado;

    public Long getCuotaId() {
        return cuotaId;
    }

    public void setCuotaId(Long cuotaId) {
        this.cuotaId = cuotaId;
    }

    public Integer getNroCuota() {
        return nroCuota;
    }

    public void setNroCuota(Integer nroCuota) {
        this.nroCuota = nroCuota;
    }

    public BigDecimal getMontoAplicado() {
        return montoAplicado;
    }

    public void setMontoAplicado(BigDecimal montoAplicado) {
        this.montoAplicado = montoAplicado;
    }
}
