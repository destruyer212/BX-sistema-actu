package com.factura.sistemafactura.dto.dashboard;

import java.math.BigDecimal;

public class DashboardKpiResponse {

    private BigDecimal totalVentas;
    private Long cantidadNotas;
    private BigDecimal ticketPromedio;
    private BigDecimal crecimientoPct;
    private DashboardTopEntry topVendedor;
    private DashboardTopEntry topCliente;

    public BigDecimal getTotalVentas() {
        return totalVentas;
    }

    public void setTotalVentas(BigDecimal totalVentas) {
        this.totalVentas = totalVentas;
    }

    public Long getCantidadNotas() {
        return cantidadNotas;
    }

    public void setCantidadNotas(Long cantidadNotas) {
        this.cantidadNotas = cantidadNotas;
    }

    public BigDecimal getTicketPromedio() {
        return ticketPromedio;
    }

    public void setTicketPromedio(BigDecimal ticketPromedio) {
        this.ticketPromedio = ticketPromedio;
    }

    public BigDecimal getCrecimientoPct() {
        return crecimientoPct;
    }

    public void setCrecimientoPct(BigDecimal crecimientoPct) {
        this.crecimientoPct = crecimientoPct;
    }

    public DashboardTopEntry getTopVendedor() {
        return topVendedor;
    }

    public void setTopVendedor(DashboardTopEntry topVendedor) {
        this.topVendedor = topVendedor;
    }

    public DashboardTopEntry getTopCliente() {
        return topCliente;
    }

    public void setTopCliente(DashboardTopEntry topCliente) {
        this.topCliente = topCliente;
    }
}
