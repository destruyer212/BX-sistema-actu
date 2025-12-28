package com.factura.sistemafactura.dto.facturacion.comprobante;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ComprobanteSunatBajaResponse {

    private Long id;
    private String tipo;
    private String numero;
    private String receptorNombre;
    private String receptorNumDoc;
    private LocalDateTime fechaRespuestaBaja;
    private BigDecimal total;
    private String sunatBajaEstado;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getReceptorNombre() {
        return receptorNombre;
    }

    public void setReceptorNombre(String receptorNombre) {
        this.receptorNombre = receptorNombre;
    }

    public String getReceptorNumDoc() {
        return receptorNumDoc;
    }

    public void setReceptorNumDoc(String receptorNumDoc) {
        this.receptorNumDoc = receptorNumDoc;
    }

    public LocalDateTime getFechaRespuestaBaja() {
        return fechaRespuestaBaja;
    }

    public void setFechaRespuestaBaja(LocalDateTime fechaRespuestaBaja) {
        this.fechaRespuestaBaja = fechaRespuestaBaja;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getSunatBajaEstado() {
        return sunatBajaEstado;
    }

    public void setSunatBajaEstado(String sunatBajaEstado) {
        this.sunatBajaEstado = sunatBajaEstado;
    }
}
