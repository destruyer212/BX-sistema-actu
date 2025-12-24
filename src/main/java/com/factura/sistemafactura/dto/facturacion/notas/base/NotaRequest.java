package com.factura.sistemafactura.dto.facturacion.notas.base;

import com.factura.sistemafactura.entity.enums.ModoNota;

import java.util.List;

public class NotaRequest {

    private Long id;
    private String serie;
    private Long comprobanteId;
    private String motivoCodigo;
    private String motivoDescripcion;
    private ModoNota modo;
    private Boolean afectaStock;
    private Long almacenId;
    private List<NotaDetalleRequest> detalles;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Long getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Long comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public String getMotivoCodigo() {
        return motivoCodigo;
    }

    public void setMotivoCodigo(String motivoCodigo) {
        this.motivoCodigo = motivoCodigo;
    }

    public String getMotivoDescripcion() {
        return motivoDescripcion;
    }

    public void setMotivoDescripcion(String motivoDescripcion) {
        this.motivoDescripcion = motivoDescripcion;
    }

    public ModoNota getModo() {
        return modo;
    }

    public void setModo(ModoNota modo) {
        this.modo = modo;
    }

    public Boolean getAfectaStock() {
        return afectaStock;
    }

    public void setAfectaStock(Boolean afectaStock) {
        this.afectaStock = afectaStock;
    }

    public Long getAlmacenId() {
        return almacenId;
    }

    public void setAlmacenId(Long almacenId) {
        this.almacenId = almacenId;
    }

    public List<NotaDetalleRequest> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<NotaDetalleRequest> detalles) {
        this.detalles = detalles;
    }
}
