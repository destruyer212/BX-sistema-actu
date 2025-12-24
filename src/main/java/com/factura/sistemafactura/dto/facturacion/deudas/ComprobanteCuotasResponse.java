package com.factura.sistemafactura.dto.facturacion.deudas;

import java.util.List;

public class ComprobanteCuotasResponse {

    private Long comprobanteId;
    private List<ComprobanteCuotaItemResponse> cuotas;
    private ComprobanteCuotasResumenResponse resumen;

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public List<ComprobanteCuotaItemResponse> getCuotas() {
        return cuotas;
    }

    public void setCuotas(List<ComprobanteCuotaItemResponse> cuotas) {
        this.cuotas = cuotas;
    }

    public ComprobanteCuotasResumenResponse getResumen() {
        return resumen;
    }

    public void setResumen(ComprobanteCuotasResumenResponse resumen) {
        this.resumen = resumen;
    }
}
