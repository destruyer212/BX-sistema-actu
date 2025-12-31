package com.factura.sistemafactura.dto.facturacion.pagos;

import java.util.List;

public class ActualizarPagoRequest {

    private String banco;
    private String referenciaBanco;
    private String observacion;
    private List<PagoEvidenciaRequest> evidencias;

    public String getBanco() {
        return banco;
    }

    public void setBanco(String banco) {
        this.banco = banco;
    }

    public String getReferenciaBanco() {
        return referenciaBanco;
    }

    public void setReferenciaBanco(String referenciaBanco) {
        this.referenciaBanco = referenciaBanco;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public List<PagoEvidenciaRequest> getEvidencias() {
        return evidencias;
    }

    public void setEvidencias(List<PagoEvidenciaRequest> evidencias) {
        this.evidencias = evidencias;
    }
}
