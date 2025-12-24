package com.factura.sistemafactura.dto.inventario.jobs;

import java.util.List;

public class InventarioJobProgresoResponse {
    private Long jobId;
    private String estado;
    private int total;
    private int done;
    private List<InventarioJobErrorResponse> errores;

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getDone() {
        return done;
    }

    public void setDone(int done) {
        this.done = done;
    }

    public List<InventarioJobErrorResponse> getErrores() {
        return errores;
    }

    public void setErrores(List<InventarioJobErrorResponse> errores) {
        this.errores = errores;
    }
}
