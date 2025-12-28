package com.factura.sistemafactura.dto.dashboard;

import java.math.BigDecimal;

public class DashboardTopEntry {

    private String nombre;
    private BigDecimal total;

    public DashboardTopEntry() {
    }

    public DashboardTopEntry(String nombre, BigDecimal total) {
        this.nombre = nombre;
        this.total = total;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
