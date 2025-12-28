package com.factura.sistemafactura.dto.dashboard;

public class DashboardSummaryResponse {

    private DashboardKpiResponse kpis;

    public DashboardSummaryResponse() {
    }

    public DashboardSummaryResponse(DashboardKpiResponse kpis) {
        this.kpis = kpis;
    }

    public DashboardKpiResponse getKpis() {
        return kpis;
    }

    public void setKpis(DashboardKpiResponse kpis) {
        this.kpis = kpis;
    }
}
