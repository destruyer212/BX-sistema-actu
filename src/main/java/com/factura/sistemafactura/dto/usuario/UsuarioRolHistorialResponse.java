package com.factura.sistemafactura.dto.usuario;

import com.factura.sistemafactura.entity.seguridad.Rol;
import com.factura.sistemafactura.entity.personas.UsuarioRolHistorial;

import java.time.LocalDateTime;

public class UsuarioRolHistorialResponse {

    private Long id;
    private Long rolAnteriorId;
    private String rolAnteriorNombre;
    private Long rolNuevoId;
    private String rolNuevoNombre;
    private Long cambiadoPorId;
    private String cambiadoPorUsuario;
    private LocalDateTime fechaCambio;
    private String motivo;

    public static UsuarioRolHistorialResponse from(UsuarioRolHistorial historial) {
        if (historial == null) {
            return null;
        }
        UsuarioRolHistorialResponse dto = new UsuarioRolHistorialResponse();
        dto.setId(historial.getId());
        Rol rolAnterior = historial.getRolAnterior();
        Rol rolNuevo = historial.getRolNuevo();
        dto.setRolAnteriorId(rolAnterior != null ? rolAnterior.getId() : null);
        dto.setRolAnteriorNombre(rolAnterior != null ? rolAnterior.getNombre() : null);
        dto.setRolNuevoId(rolNuevo != null ? rolNuevo.getId() : null);
        dto.setRolNuevoNombre(rolNuevo != null ? rolNuevo.getNombre() : null);
        if (historial.getCambiadoPor() != null) {
            dto.setCambiadoPorId(historial.getCambiadoPor().getId());
            dto.setCambiadoPorUsuario(historial.getCambiadoPor().getUsuario());
        }
        dto.setFechaCambio(historial.getFechaCambio());
        dto.setMotivo(historial.getMotivo());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRolAnteriorId() {
        return rolAnteriorId;
    }

    public void setRolAnteriorId(Long rolAnteriorId) {
        this.rolAnteriorId = rolAnteriorId;
    }

    public String getRolAnteriorNombre() {
        return rolAnteriorNombre;
    }

    public void setRolAnteriorNombre(String rolAnteriorNombre) {
        this.rolAnteriorNombre = rolAnteriorNombre;
    }

    public Long getRolNuevoId() {
        return rolNuevoId;
    }

    public void setRolNuevoId(Long rolNuevoId) {
        this.rolNuevoId = rolNuevoId;
    }

    public String getRolNuevoNombre() {
        return rolNuevoNombre;
    }

    public void setRolNuevoNombre(String rolNuevoNombre) {
        this.rolNuevoNombre = rolNuevoNombre;
    }

    public Long getCambiadoPorId() {
        return cambiadoPorId;
    }

    public void setCambiadoPorId(Long cambiadoPorId) {
        this.cambiadoPorId = cambiadoPorId;
    }

    public String getCambiadoPorUsuario() {
        return cambiadoPorUsuario;
    }

    public void setCambiadoPorUsuario(String cambiadoPorUsuario) {
        this.cambiadoPorUsuario = cambiadoPorUsuario;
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
