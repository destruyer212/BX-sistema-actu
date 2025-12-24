package com.factura.sistemafactura.dto.facturacion.deudas;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ClienteDeudaResponse {

    private Long clienteId;
    private String documento;
    private String nombre;
    private BigDecimal totalDeudaPendiente;
    private Integer cantCuotasPendientes;
    private Integer cantCuotasVencidas;
    private LocalDate ultimoVencimiento;
    private LocalDate proximoVencimiento;

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getTotalDeudaPendiente() {
        return totalDeudaPendiente;
    }

    public void setTotalDeudaPendiente(BigDecimal totalDeudaPendiente) {
        this.totalDeudaPendiente = totalDeudaPendiente;
    }

    public Integer getCantCuotasPendientes() {
        return cantCuotasPendientes;
    }

    public void setCantCuotasPendientes(Integer cantCuotasPendientes) {
        this.cantCuotasPendientes = cantCuotasPendientes;
    }

    public Integer getCantCuotasVencidas() {
        return cantCuotasVencidas;
    }

    public void setCantCuotasVencidas(Integer cantCuotasVencidas) {
        this.cantCuotasVencidas = cantCuotasVencidas;
    }

    public LocalDate getUltimoVencimiento() {
        return ultimoVencimiento;
    }

    public void setUltimoVencimiento(LocalDate ultimoVencimiento) {
        this.ultimoVencimiento = ultimoVencimiento;
    }

    public LocalDate getProximoVencimiento() {
        return proximoVencimiento;
    }

    public void setProximoVencimiento(LocalDate proximoVencimiento) {
        this.proximoVencimiento = proximoVencimiento;
    }
}
