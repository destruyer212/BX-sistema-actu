package com.factura.sistemafactura.entity.almacen;

import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.entity.personas.Proveedor;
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
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "operacion_compra")
public class OperacionCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OperacionCompraOrigen origen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    @Column(name = "fecha_operacion", updatable = false)
    private LocalDateTime fechaOperacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false)
    private Usuario creadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regularizado_por")
    private Usuario regularizadoPor;

    @Column(name = "fecha_regularizacion")
    private LocalDateTime fechaRegularizacion;

    @Column(length = 255)
    private String observacion;

    @OneToMany(mappedBy = "operacionCompra")
    private List<MovimientoStock> movimientos = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (fechaOperacion == null) {
            fechaOperacion = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OperacionCompraOrigen getOrigen() {
        return origen;
    }

    public void setOrigen(OperacionCompraOrigen origen) {
        this.origen = origen;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public LocalDateTime getFechaOperacion() {
        return fechaOperacion;
    }

    public void setFechaOperacion(LocalDateTime fechaOperacion) {
        this.fechaOperacion = fechaOperacion;
    }

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public Usuario getRegularizadoPor() {
        return regularizadoPor;
    }

    public void setRegularizadoPor(Usuario regularizadoPor) {
        this.regularizadoPor = regularizadoPor;
    }

    public LocalDateTime getFechaRegularizacion() {
        return fechaRegularizacion;
    }

    public void setFechaRegularizacion(LocalDateTime fechaRegularizacion) {
        this.fechaRegularizacion = fechaRegularizacion;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public List<MovimientoStock> getMovimientos() {
        return movimientos;
    }

    public void setMovimientos(List<MovimientoStock> movimientos) {
        this.movimientos = movimientos;
    }
}
