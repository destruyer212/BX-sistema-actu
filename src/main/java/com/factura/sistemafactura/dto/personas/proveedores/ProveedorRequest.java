package com.factura.sistemafactura.dto.personas.proveedores;

import com.factura.sistemafactura.dto.catalogos.CuentaBancariaRequest;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

public class ProveedorRequest {

    @NotNull
    private Long tipoProveedorId;

    @NotNull
    private Long tipoPersonaId;

    @NotNull
    private Long tipoDocumentoId;

    @NotBlank
    private String numeroDocumento;

    private String nombre;
    private String direccion;
    private String telefono;
    private String celular;
    private String correo;
    private String paginaWeb;
    private String responsable;

    private List<CuentaBancariaRequest> cuentas;

    public Long getTipoProveedorId() {
        return tipoProveedorId;
    }

    public void setTipoProveedorId(Long tipoProveedorId) {
        this.tipoProveedorId = tipoProveedorId;
    }

    public Long getTipoPersonaId() {
        return tipoPersonaId;
    }

    public void setTipoPersonaId(Long tipoPersonaId) {
        this.tipoPersonaId = tipoPersonaId;
    }

    public Long getTipoDocumentoId() {
        return tipoDocumentoId;
    }

    public void setTipoDocumentoId(Long tipoDocumentoId) {
        this.tipoDocumentoId = tipoDocumentoId;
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

    public List<CuentaBancariaRequest> getCuentas() {
        return cuentas;
    }

    public void setCuentas(List<CuentaBancariaRequest> cuentas) {
        this.cuentas = cuentas;
    }
}
