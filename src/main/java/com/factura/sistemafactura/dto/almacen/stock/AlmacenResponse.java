package com.factura.sistemafactura.dto.almacen.stock;

import com.factura.sistemafactura.entity.almacen.Almacen;

import java.time.LocalDateTime;

public class AlmacenResponse {

    private Long id;
    private Integer numero;
    private String nombre;
    private String ubicacion;
    private String estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaBaja;
    private Integer totalStock;

    public static AlmacenResponse from(Almacen almacen) {
        AlmacenResponse dto = new AlmacenResponse();
        dto.setId(almacen.getId());
        dto.setNumero(almacen.getNumero());
        dto.setNombre(almacen.getNombre());
        dto.setUbicacion(almacen.getUbicacion());
        dto.setEstado(almacen.getEstado());
        dto.setFechaCreacion(almacen.getFechaCreacion());
        dto.setFechaBaja(almacen.getFechaBaja());
        dto.setTotalStock(0);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getNumero() {
        return numero;
    }

    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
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

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }

    public Integer getTotalStock() {
        return totalStock;
    }

    public void setTotalStock(Integer totalStock) {
        this.totalStock = totalStock;
    }
}
