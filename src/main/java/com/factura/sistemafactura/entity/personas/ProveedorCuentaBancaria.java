package com.factura.sistemafactura.entity.personas;

import com.factura.sistemafactura.entity.catalogos.Banco;
import com.factura.sistemafactura.entity.converter.EstadoRegistroConverter;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.ForeignKey;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "proveedor_cuenta_bancaria",
        uniqueConstraints = @UniqueConstraint(name = "uq_proveedor_banco_cuenta", columnNames = {"proveedor_id", "banco_id", "numero_cuenta"}))
public class ProveedorCuentaBancaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pc_proveedor"))
    private Proveedor proveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "banco_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pc_banco"))
    private Banco banco;

    @Column(name = "numero_cuenta", length = 50)
    private String numeroCuenta;

    @Column(name = "numero_cci", length = 50)
    private String numeroCci;

    @Column(length = 10)
    @Convert(converter = EstadoRegistroConverter.class)
    private EstadoRegistro estado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false, foreignKey = @ForeignKey(name = "fk_pc_creado_por"))
    private Usuario creadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "editado_por", foreignKey = @ForeignKey(name = "fk_pc_editado_por"))
    private Usuario editadoPor;

    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_edicion")
    private LocalDateTime fechaEdicion;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        fechaCreacion = now;
        fechaEdicion = now;
        if (estado == null) {
            estado = EstadoRegistro.ACTIVO;
        }
    }

    @PreUpdate
    public void preUpdate() {
        fechaEdicion = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Banco getBanco() {
        return banco;
    }

    public void setBanco(Banco banco) {
        this.banco = banco;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public void setNumeroCuenta(String numeroCuenta) {
        this.numeroCuenta = numeroCuenta;
    }

    public String getNumeroCci() {
        return numeroCci;
    }

    public void setNumeroCci(String numeroCci) {
        this.numeroCci = numeroCci;
    }

    public EstadoRegistro getEstado() {
        return estado;
    }

    public void setEstado(EstadoRegistro estado) {
        this.estado = estado;
    }

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public Usuario getEditadoPor() {
        return editadoPor;
    }

    public void setEditadoPor(Usuario editadoPor) {
        this.editadoPor = editadoPor;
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
}
