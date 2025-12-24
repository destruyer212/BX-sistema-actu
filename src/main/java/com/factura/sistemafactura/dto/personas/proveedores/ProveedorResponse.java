package com.factura.sistemafactura.dto.personas.proveedores;

import com.factura.sistemafactura.dto.catalogos.CuentaBancariaResponse;
import java.time.LocalDateTime;
import java.util.List;

public class ProveedorResponse {

    private Long id;

    private Long tipoProveedorId;
    private String tipoProveedorNombre;

    private Long tipoPersonaId;
    private String tipoPersonaNombre;

    private Long tipoDocumentoId;
    private String tipoDocumentoNombre;

    private String numeroDocumento;
    private String nombre;
    private String direccion;

    private String telefono;
    private String celular;
    private String correo;
    private String paginaWeb;
    private String responsable;

    private List<CuentaBancariaResponse> cuentas;

    private String estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEdicion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTipoProveedorId() {
        return tipoProveedorId;
    }

    public void setTipoProveedorId(Long tipoProveedorId) {
        this.tipoProveedorId = tipoProveedorId;
    }

    public String getTipoProveedorNombre() {
        return tipoProveedorNombre;
    }

    public void setTipoProveedorNombre(String tipoProveedorNombre) {
        this.tipoProveedorNombre = tipoProveedorNombre;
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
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

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPaginaWeb() {
        return paginaWeb;
    }

    public void setPaginaWeb(String paginaWeb) {
        this.paginaWeb = paginaWeb;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(String responsable) {
        this.responsable = responsable;
    }

    public List<CuentaBancariaResponse> getCuentas() {
        return cuentas;
    }

    public void setCuentas(List<CuentaBancariaResponse> cuentas) {
        this.cuentas = cuentas;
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

}
