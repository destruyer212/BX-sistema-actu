package com.factura.sistemafactura.entity.catalogos;

import com.factura.sistemafactura.entity.enums.EstadoRegistro;

import com.factura.sistemafactura.entity.converter.EstadoRegistroConverter;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

@Entity
@Table(name = "tipo_medio_contacto", uniqueConstraints = @UniqueConstraint(name = "uk_tipo_medio_contacto_codigo", columnNames = "codigo"))
public class TipoMedioContacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, unique = true)
    private String codigo;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(length = 10)
    @Convert(converter = EstadoRegistroConverter.class)
    private EstadoRegistro estado;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoRegistro.ACTIVO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public EstadoRegistro getEstado() {
        return estado;
    }

    public void setEstado(EstadoRegistro estado) {
        this.estado = estado;
    }
}
