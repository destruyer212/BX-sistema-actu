package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;

public class ComprobanteCuotasResumenResponse {

    private BigDecimal total;
    private BigDecimal totalPagado;
    private BigDecimal totalSaldo;
    private Integer cantPendientes;
    private Integer cantVencidas;
    private Integer cantPagadas;

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getTotalSaldo() {
        return totalSaldo;
    }

    public void setTotalSaldo(BigDecimal totalSaldo) {
        this.totalSaldo = totalSaldo;
    }

    public Integer getCantPendientes() {
        return cantPendientes;
    }

    public void setCantPendientes(Integer cantPendientes) {
        this.cantPendientes = cantPendientes;
    }

    public Integer getCantVencidas() {
        return cantVencidas;
    }

    public void setCantVencidas(Integer cantVencidas) {
        this.cantVencidas = cantVencidas;
    }

    public Integer getCantPagadas() {
        return cantPagadas;
    }

    public void setCantPagadas(Integer cantPagadas) {
        this.cantPagadas = cantPagadas;
    }
}
