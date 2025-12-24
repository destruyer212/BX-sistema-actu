package com.factura.sistemafactura.dto.facturacion.pagos;

import java.math.BigDecimal;

public class PagoAplicacionRequest {

    private Long cuotaId;
    private BigDecimal montoAplicado;

    public Long getCuotaId() {
        return cuotaId;
    }

    public void setCuotaId(Long cuotaId) {
        this.cuotaId = cuotaId;
    }

    public BigDecimal getMontoAplicado() {
        return montoAplicado;
    }

    public void setMontoAplicado(BigDecimal montoAplicado) {
        this.montoAplicado = montoAplicado;
    }
}
