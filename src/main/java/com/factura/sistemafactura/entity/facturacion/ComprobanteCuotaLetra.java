package com.factura.sistemafactura.entity.facturacion;

import com.factura.sistemafactura.entity.enums.EstadoLetra;
import com.factura.sistemafactura.entity.personas.Usuario;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "comprobante_cuota_letra",
        uniqueConstraints = @UniqueConstraint(name = "uk_ccl_cuota", columnNames = "cuota_id"))
public class ComprobanteCuotaLetra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuota_id", nullable = false)
    private ComprobanteCuota cuota;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoLetra estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignada_por")
    private Usuario asignadaPor;

    @Column(name = "fecha_asignacion", nullable = false)
    private LocalDateTime fechaAsignacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulado_por")
    private Usuario anuladoPor;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    @Column(name = "anulado_motivo", length = 255)
    private String anuladoMotivo;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoLetra.ASIGNADA;
        }
        if (fechaAsignacion == null) {
            fechaAsignacion = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ComprobanteCuota getCuota() {
        return cuota;
    }

    public void setCuota(ComprobanteCuota cuota) {
        this.cuota = cuota;
    }

    public EstadoLetra getEstado() {
        return estado;
    }

    public void setEstado(EstadoLetra estado) {
        this.estado = estado;
    }

    public Usuario getAsignadaPor() {
        return asignadaPor;
    }

    public void setAsignadaPor(Usuario asignadaPor) {
        this.asignadaPor = asignadaPor;
    }

    public LocalDateTime getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDateTime fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public Usuario getAnuladoPor() {
        return anuladoPor;
    }

    public void setAnuladoPor(Usuario anuladoPor) {
        this.anuladoPor = anuladoPor;
    }

    public LocalDateTime getFechaAnulacion() {
        return fechaAnulacion;
    }

    public void setFechaAnulacion(LocalDateTime fechaAnulacion) {
        this.fechaAnulacion = fechaAnulacion;
    }

    public String getAnuladoMotivo() {
        return anuladoMotivo;
    }

    public void setAnuladoMotivo(String anuladoMotivo) {
        this.anuladoMotivo = anuladoMotivo;
    }
}
