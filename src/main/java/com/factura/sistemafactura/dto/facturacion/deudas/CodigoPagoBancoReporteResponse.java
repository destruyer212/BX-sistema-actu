package com.factura.sistemafactura.dto.facturacion.deudas;

public class CodigoPagoBancoReporteResponse {

    private long cuotasSinCodigo;
    private long cuotasConCodigoSinFuente;

    public long getCuotasSinCodigo() {
        return cuotasSinCodigo;
    }

    public void setCuotasSinCodigo(long cuotasSinCodigo) {
        this.cuotasSinCodigo = cuotasSinCodigo;
    }

    public long getCuotasConCodigoSinFuente() {
        return cuotasConCodigoSinFuente;
    }

    public void setCuotasConCodigoSinFuente(long cuotasConCodigoSinFuente) {
        this.cuotasConCodigoSinFuente = cuotasConCodigoSinFuente;
    }
}
