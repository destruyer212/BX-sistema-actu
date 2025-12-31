package com.factura.sistemafactura.entity.comprobanteAntiguo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "comprobantes_export", schema = "kevinPruebas")
public class ComprobanteExport {

    @Id
    @Column(name = "comprobanteId")
    private Integer comprobanteId;

    @Column(name = "tipoComprobId")
    private Integer tipoComprobId;

    @Column(name = "serieComprob", length = 45)
    private String serieComprob;

    @Column(name = "numComprob", length = 45)
    private String numComprob;

    @Column(name = "fecha_emision")
    private LocalDateTime fechaEmision;

    @Column(name = "clienteId")
    private Integer clienteId;

    @Column(name = "personaid")
    private Integer personaId;

    @Column(name = "tipodocumento_id")
    private Integer tipoDocumentoId;

    @Column(name = "cliente_documento", length = 150)
    private String clienteDocumento;

    @Column(name = "cliente_nombre", length = 300)
    private String clienteNombre;

    @Column(name = "cliente_direccion", length = 300)
    private String clienteDireccion;

    @Column(name = "cliente_ubigeo", length = 6)
    private String clienteUbigeo;

    @Column(name = "correo", length = 100)
    private String correo;

    @Column(name = "telefonocon", length = 400)
    private String telefonocon;

    @Column(name = "contacto", length = 400)
    private String contacto;

    @Column(name = "formaPagoId")
    private Integer formaPagoId;

    @Column(name = "tipoCondPagoId")
    private Integer tipoCondPagoId;

    @Column(name = "periodoCondPago", length = 45)
    private String periodoCondPago;

    @Column(name = "diasVctoPag")
    private Integer diasVctoPag;

    @Column(name = "cuotVctoPag")
    private Integer cuotVctoPag;

    @Column(name = "obsVctoPag", length = 360)
    private String obsVctoPag;

    @Column(name = "tipo_pago", length = 10)
    private String tipoPago;

    @Column(name = "subTotal", precision = 10, scale = 2)
    private BigDecimal subTotal;

    @Column(name = "igvTotal", precision = 10, scale = 2)
    private BigDecimal igvTotal;

    @Column(name = "total", precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "estadoId")
    private Integer estadoId;

    @Column(name = "created_user")
    private Integer createdUser;

    @Column(name = "updated_user")
    private Integer updatedUser;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Integer getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Integer comprobanteId) {
        this.comprobanteId = comprobanteId;
    }

    public Integer getTipoComprobId() {
        return tipoComprobId;
    }

    public void setTipoComprobId(Integer tipoComprobId) {
        this.tipoComprobId = tipoComprobId;
    }

    public String getSerieComprob() {
        return serieComprob;
    }

    public void setSerieComprob(String serieComprob) {
        this.serieComprob = serieComprob;
    }

    public String getNumComprob() {
        return numComprob;
    }

    public void setNumComprob(String numComprob) {
        this.numComprob = numComprob;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public Integer getPersonaId() {
        return personaId;
    }

    public void setPersonaId(Integer personaId) {
        this.personaId = personaId;
    }

    public Integer getTipoDocumentoId() {
        return tipoDocumentoId;
    }

    public void setTipoDocumentoId(Integer tipoDocumentoId) {
        this.tipoDocumentoId = tipoDocumentoId;
    }

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteDireccion() {
        return clienteDireccion;
    }

    public void setClienteDireccion(String clienteDireccion) {
        this.clienteDireccion = clienteDireccion;
    }

    public String getClienteUbigeo() {
        return clienteUbigeo;
    }

    public void setClienteUbigeo(String clienteUbigeo) {
        this.clienteUbigeo = clienteUbigeo;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefonocon() {
        return telefonocon;
    }

    public void setTelefonocon(String telefonocon) {
        this.telefonocon = telefonocon;
    }

    public String getContacto() {
        return contacto;
    }

    public void setContacto(String contacto) {
        this.contacto = contacto;
    }

    public Integer getFormaPagoId() {
        return formaPagoId;
    }

    public void setFormaPagoId(Integer formaPagoId) {
        this.formaPagoId = formaPagoId;
    }

    public Integer getTipoCondPagoId() {
        return tipoCondPagoId;
    }

    public void setTipoCondPagoId(Integer tipoCondPagoId) {
        this.tipoCondPagoId = tipoCondPagoId;
    }

    public String getPeriodoCondPago() {
        return periodoCondPago;
    }

    public void setPeriodoCondPago(String periodoCondPago) {
        this.periodoCondPago = periodoCondPago;
    }

    public Integer getDiasVctoPag() {
        return diasVctoPag;
    }

    public void setDiasVctoPag(Integer diasVctoPag) {
        this.diasVctoPag = diasVctoPag;
    }

    public Integer getCuotVctoPag() {
        return cuotVctoPag;
    }

    public void setCuotVctoPag(Integer cuotVctoPag) {
        this.cuotVctoPag = cuotVctoPag;
    }

    public String getObsVctoPag() {
        return obsVctoPag;
    }

    public void setObsVctoPag(String obsVctoPag) {
        this.obsVctoPag = obsVctoPag;
    }

    public String getTipoPago() {
        return tipoPago;
    }

    public void setTipoPago(String tipoPago) {
        this.tipoPago = tipoPago;
    }

    public BigDecimal getSubTotal() {
        return subTotal;
    }

    public void setSubTotal(BigDecimal subTotal) {
        this.subTotal = subTotal;
    }

    public BigDecimal getIgvTotal() {
        return igvTotal;
    }

    public void setIgvTotal(BigDecimal igvTotal) {
        this.igvTotal = igvTotal;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Integer getEstadoId() {
        return estadoId;
    }

    public void setEstadoId(Integer estadoId) {
        this.estadoId = estadoId;
    }

    public Integer getCreatedUser() {
        return createdUser;
    }

    public void setCreatedUser(Integer createdUser) {
        this.createdUser = createdUser;
    }

    public Integer getUpdatedUser() {
        return updatedUser;
    }

    public void setUpdatedUser(Integer updatedUser) {
        this.updatedUser = updatedUser;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
