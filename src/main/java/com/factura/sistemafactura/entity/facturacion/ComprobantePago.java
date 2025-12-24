package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.personas.Usuario;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "comprobante_pago")
public class ComprobantePago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comprobante_id")
    private ComprobanteVenta comprobante;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    @Column(name = "monto_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoTotal;

    @Column(name = "referencia_banco", length = 80, unique = true)
    private String referenciaBanco;

    @Column(length = 80)
    private String banco;

    @Column(length = 255)
    private String observacion;

    @Column(name = "evidencia_url", length = 255)
    private String evidenciaUrl;

    @Column(name = "evidencia_nombre", length = 255)
    private String evidenciaNombre;

    @Column(name = "evidencia_mime", length = 80)
    private String evidenciaMime;

    @Column(name = "evidencia_fecha")
    private LocalDateTime evidenciaFecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evidencia_usuario_id")
    private Usuario evidenciaUsuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;

    @OneToMany(mappedBy = "pago", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ComprobantePagoDetalle> detalles = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (fechaPago == null) {
            fechaPago = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public ComprobanteVenta getComprobante() {
        return comprobante;
    }

    public void setComprobante(ComprobanteVenta comprobante) {
        this.comprobante = comprobante;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }

    public String getReferenciaBanco() {
        return referenciaBanco;
    }

    public void setReferenciaBanco(String referenciaBanco) {
        this.referenciaBanco = referenciaBanco;
    }

    public String getBanco() {
        return banco;
    }

    public void setBanco(String banco) {
        this.banco = banco;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public String getEvidenciaUrl() {
        return evidenciaUrl;
    }

    public void setEvidenciaUrl(String evidenciaUrl) {
        this.evidenciaUrl = evidenciaUrl;
    }

    public String getEvidenciaNombre() {
        return evidenciaNombre;
    }

    public void setEvidenciaNombre(String evidenciaNombre) {
        this.evidenciaNombre = evidenciaNombre;
    }

    public String getEvidenciaMime() {
        return evidenciaMime;
    }

    public void setEvidenciaMime(String evidenciaMime) {
        this.evidenciaMime = evidenciaMime;
    }

    public LocalDateTime getEvidenciaFecha() {
        return evidenciaFecha;
    }

    public void setEvidenciaFecha(LocalDateTime evidenciaFecha) {
        this.evidenciaFecha = evidenciaFecha;
    }

    public Usuario getEvidenciaUsuario() {
        return evidenciaUsuario;
    }

    public void setEvidenciaUsuario(Usuario evidenciaUsuario) {
        this.evidenciaUsuario = evidenciaUsuario;
    }

    public Usuario getRegistradoPor() {
        return registradoPor;
    }

    public void setRegistradoPor(Usuario registradoPor) {
        this.registradoPor = registradoPor;
    }

    public List<ComprobantePagoDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ComprobantePagoDetalle> detalles) {
        this.detalles = detalles;
    }
}
