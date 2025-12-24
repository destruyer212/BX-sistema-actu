package com.factura.sistemafactura.dto.catalogos;

import com.factura.sistemafactura.entity.catalogos.Categoria;

import java.time.LocalDateTime;

public class CategoriaResponse {

    private Long id;
    private String nombre;
    private String detalle;
    private String estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEdicion;
    private LocalDateTime fechaBaja;

    public static CategoriaResponse from(Categoria categoria) {
        CategoriaResponse dto = new CategoriaResponse();
        dto.setId(categoria.getId());
        dto.setNombre(categoria.getNombre());
        dto.setDetalle(categoria.getDetalle());
        dto.setEstado(categoria.isActivo() ? "Activo" : "Inactivo");
        dto.setFechaCreacion(categoria.getFechaCreacion());
        dto.setFechaEdicion(categoria.getFechaEdicion());
        dto.setFechaBaja(categoria.getFechaBaja());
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
