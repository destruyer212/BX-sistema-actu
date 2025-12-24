package com.factura.sistemafactura.dto.catalogos;

import com.factura.sistemafactura.entity.catalogos.Modelo;

import java.time.LocalDateTime;

public class ModeloResponse {

    private Long id;
    private String nombre;
    private String detalle;
    private Long marcaId;
    private String marcaNombre;
    private String estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEdicion;
    private LocalDateTime fechaBaja;

    public static ModeloResponse from(Modelo modelo) {
        ModeloResponse dto = new ModeloResponse();
        dto.id = modelo.getId();
        dto.nombre = modelo.getNombre();
        dto.detalle = modelo.getDetalle();
        dto.marcaId = modelo.getMarca() != null ? modelo.getMarca().getId() : null;
        dto.marcaNombre = modelo.getMarca() != null ? modelo.getMarca().getNombre() : null;
        dto.estado = modelo.isActivo() ? "Activo" : "Inactivo";
        dto.fechaCreacion = modelo.getFechaCreacion();
        dto.fechaEdicion = modelo.getFechaEdicion();
        dto.fechaBaja = modelo.getFechaBaja();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Long getMarcaId() {
        return marcaId;
    }

    public void setMarcaId(Long marcaId) {
        this.marcaId = marcaId;
    }

    public String getMarcaNombre() {
        return marcaNombre;
    }

    public void setMarcaNombre(String marcaNombre) {
        this.marcaNombre = marcaNombre;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaEdicion() {
        return fechaEdicion;
    }

    public void setFechaEdicion(LocalDateTime fechaEdicion) {
        this.fechaEdicion = fechaEdicion;
    }

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }
}
