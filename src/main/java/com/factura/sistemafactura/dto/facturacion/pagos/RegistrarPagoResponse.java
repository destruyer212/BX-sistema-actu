package com.factura.sistemafactura.dto.facturacion.pagos;

import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaItemResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResumenResponse;
import java.util.List;

public class RegistrarPagoResponse {

    private ComprobantePagoResponse pago;
    private List<ComprobanteCuotaItemResponse> cuotas;
    private ComprobanteCuotasResumenResponse resumen;

    public ComprobantePagoResponse getPago() {
        return pago;
    }

    public void setPago(ComprobantePagoResponse pago) {
        this.pago = pago;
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
