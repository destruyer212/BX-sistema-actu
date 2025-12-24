package com.factura.sistemafactura.dto.personas.conductores;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ConductorResponse {
    private Long id;
    private Long tipoPersonaId;
    private String tipoPersonaNombre;
    private Long tipoDocumentoId;
    private String tipoDocumentoNombre;
    private String numeroDocumento;
    private String ruc;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String celular;
    private String email;
    private String direccion;
    private String numeroLicencia;
    private String categoriaLicencia;
    private LocalDate fechaEmisionLicencia;
    private LocalDate fechaVencimientoLicencia;
    private String estado;
    private LocalDateTime fechaBaja;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
    private Long creadoPorId;
    private String creadoPorNombre;
    private Long editadoPorId;
    private String editadoPorNombre;
    private Long inactivadoPorId;
    private String inactivadoPorNombre;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTipoPersonaId() {
        return tipoPersonaId;
    }

    public void setTipoPersonaId(Long tipoPersonaId) {
        this.tipoPersonaId = tipoPersonaId;
    }

    public String getTipoPersonaNombre() {
        return tipoPersonaNombre;
    }

    public void setTipoPersonaNombre(String tipoPersonaNombre) {
        this.tipoPersonaNombre = tipoPersonaNombre;
    }

    public Long getTipoDocumentoId() {
        return tipoDocumentoId;
    }

    public void setTipoDocumentoId(Long tipoDocumentoId) {
        this.tipoDocumentoId = tipoDocumentoId;
    }

    public String getTipoDocumentoNombre() {
        return tipoDocumentoNombre;
    }

    public void setTipoDocumentoNombre(String tipoDocumentoNombre) {
        this.tipoDocumentoNombre = tipoDocumentoNombre;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCelular() {
        return celular;
    }

    public void setCelular(String celular) {
        this.celular = celular;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getNumeroLicencia() {
        return numeroLicencia;
    }

    public void setNumeroLicencia(String numeroLicencia) {
        this.numeroLicencia = numeroLicencia;
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia;
    }

    public void setCategoriaLicencia(String categoriaLicencia) {
        this.categoriaLicencia = categoriaLicencia;
    }

    public LocalDate getFechaEmisionLicencia() {
        return fechaEmisionLicencia;
    }

    public void setFechaEmisionLicencia(LocalDate fechaEmisionLicencia) {
        this.fechaEmisionLicencia = fechaEmisionLicencia;
    }

    public LocalDate getFechaVencimientoLicencia() {
        return fechaVencimientoLicencia;
    }

    public void setFechaVencimientoLicencia(LocalDate fechaVencimientoLicencia) {
        this.fechaVencimientoLicencia = fechaVencimientoLicencia;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public Long getCreadoPorId() {
        return creadoPorId;
    }

    public void setCreadoPorId(Long creadoPorId) {
        this.creadoPorId = creadoPorId;
    }

    public String getCreadoPorNombre() {
        return creadoPorNombre;
    }

    public void setCreadoPorNombre(String creadoPorNombre) {
        this.creadoPorNombre = creadoPorNombre;
    }

    public Long getEditadoPorId() {
        return editadoPorId;
    }

    public void setEditadoPorId(Long editadoPorId) {
        this.editadoPorId = editadoPorId;
    }

    public String getEditadoPorNombre() {
        return editadoPorNombre;
    }

    public void setEditadoPorNombre(String editadoPorNombre) {
        this.editadoPorNombre = editadoPorNombre;
    }

    public Long getInactivadoPorId() {
        return inactivadoPorId;
    }

    public void setInactivadoPorId(Long inactivadoPorId) {
        this.inactivadoPorId = inactivadoPorId;
    }

    public String getInactivadoPorNombre() {
        return inactivadoPorNombre;
    }

    public void setInactivadoPorNombre(String inactivadoPorNombre) {
        this.inactivadoPorNombre = inactivadoPorNombre;
    }
}
