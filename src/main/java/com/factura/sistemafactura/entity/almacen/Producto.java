package com.factura.sistemafactura.entity.almacen;

import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.entity.catalogos.Modelo;
import com.factura.sistemafactura.entity.converter.EstadoRegistroConverter;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.personas.Usuario;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String nombre;

    @Column(length = 255)
    private String detalle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne
    @JoinColumn(name = "modelo_id")
    private Modelo modelo;

    @Column(name = "codigo_inventario", nullable = false, length = 50, unique = true)
    private String codigoInventario;

    @Convert(converter = EstadoRegistroConverter.class)
    @Column(nullable = false, length = 20)
    private EstadoRegistro estado;

    @Column(name = "precio_compra", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioCompra;

    @Column(name = "precio_mayor", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioMayor;

    @Column(name = "precio_preferencial", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioPreferencial;

    @Column(name = "precio_oferta", precision = 10, scale = 2)
    private BigDecimal precioOferta;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "precio_r", precision = 10, scale = 2)
    private BigDecimal precioR;

    @Column(name = "afecto_igv")
    private Boolean afectoIgv = Boolean.TRUE;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_igv", length = 15)
    private TipoIgv tipoIgv = TipoIgv.GRAVADO;

    @Column(length = 255)
    private String foto;

    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_edicion")
    private LocalDateTime fechaEdicion;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = EstadoRegistro.ACTIVO;
        }
        LocalDateTime now = LocalDateTime.now();
        fechaCreacion = now;
        fechaEdicion = now;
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Modelo getModelo() {
        return modelo;
    }

    public void setModelo(Modelo modelo) {
        this.modelo = modelo;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
    }

    public EstadoRegistro getEstado() {
        return estado;
    }

    public void setEstado(EstadoRegistro estado) {
        this.estado = estado;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public BigDecimal getPrecioMayor() {
        return precioMayor;
    }

    public void setPrecioMayor(BigDecimal precioMayor) {
        this.precioMayor = precioMayor;
    }

    public BigDecimal getPrecioPreferencial() {
        return precioPreferencial;
    }

    public void setPrecioPreferencial(BigDecimal precioPreferencial) {
        this.precioPreferencial = precioPreferencial;
    }

    public BigDecimal getPrecioOferta() {
        return precioOferta;
    }

    public void setPrecioOferta(BigDecimal precioOferta) {
        this.precioOferta = precioOferta;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public BigDecimal getPrecioR() {
        return precioR;
    }

    public void setPrecioR(BigDecimal precioR) {
        this.precioR = precioR;
    }

    public Boolean getAfectoIgv() {
        return afectoIgv;
    }

    public void setAfectoIgv(Boolean afectoIgv) {
        this.afectoIgv = afectoIgv;
    }

    public TipoIgv getTipoIgv() {
        return tipoIgv;
    }

    public void setTipoIgv(TipoIgv tipoIgv) {
        this.tipoIgv = tipoIgv;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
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

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }
}
