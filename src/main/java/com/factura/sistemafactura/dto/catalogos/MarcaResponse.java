package com.factura.sistemafactura.dto.catalogos;

import com.factura.sistemafactura.entity.catalogos.Marca;

import java.time.LocalDateTime;

public class MarcaResponse {

    private Long id;
    private String nombre;
    private String detalle;
    private String estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEdicion;
    private LocalDateTime fechaBaja;

    public static MarcaResponse from(Marca marca) {
        MarcaResponse dto = new MarcaResponse();
        dto.id = marca.getId();
        dto.nombre = marca.getNombre();
        dto.detalle = marca.getDetalle();
        dto.estado = marca.isActivo() ? "Activo" : "Inactivo";
        dto.fechaCreacion = marca.getFechaCreacion();
        dto.fechaEdicion = marca.getFechaEdicion();
        dto.fechaBaja = marca.getFechaBaja();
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
