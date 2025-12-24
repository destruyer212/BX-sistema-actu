package com.factura.sistemafactura.entity.personas;

import com.factura.sistemafactura.entity.seguridad.Rol;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuario_rol_historial")
public class UsuarioRolHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rol_anterior_id")
    private Rol rolAnterior;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rol_nuevo_id", nullable = false)
    private Rol rolNuevo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cambiado_por", nullable = false)
    private Usuario cambiadoPor;

    @Column(name = "fecha_cambio", nullable = false)
    private LocalDateTime fechaCambio;

    @Column(length = 255)
    private String motivo;

    @PrePersist
    public void prePersist() {
        fechaCambio = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Rol getRolAnterior() {
        return rolAnterior;
    }

    public void setRolAnterior(Rol rolAnterior) {
        this.rolAnterior = rolAnterior;
    }

    public Rol getRolNuevo() {
        return rolNuevo;
    }

    public void setRolNuevo(Rol rolNuevo) {
        this.rolNuevo = rolNuevo;
    }

    public Usuario getCambiadoPor() {
        return cambiadoPor;
    }

    public void setCambiadoPor(Usuario cambiadoPor) {
        this.cambiadoPor = cambiadoPor;
    }

    public LocalDateTime getFechaCambio() {
        return fechaCambio;
    }

    public void setFechaCambio(LocalDateTime fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
