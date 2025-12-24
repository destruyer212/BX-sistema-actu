package com.factura.sistemafactura.dto.inventario.jobs;

public class InventarioJobResponse {
    private Long jobId;
    private int total;

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }
}
