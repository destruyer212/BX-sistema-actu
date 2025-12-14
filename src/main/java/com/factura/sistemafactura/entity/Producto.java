package com.factura.sistemafactura.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String categoria;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Column(name = "cod_inventario", nullable = false, length = 50, unique = true)
    private String codInventario;

    @Column(name = "precio_unitario", nullable = false, precision = 15, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "precio_compra", nullable = false, precision = 15, scale = 2)
    private BigDecimal precioCompra;

    @Column(name = "precio_mayor", nullable = false, precision = 15, scale = 2)
    private BigDecimal precioMayor;

    @Column(nullable = false)
    private Integer stock;

    @Column(name = "desc_area", length = 255)
    private String descArea;

    @Column(length = 50)
    private String estado;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "almacen_1")
    private Integer almacen1;

    @Column(name = "almacen_2")
    private Integer almacen2;

    @Column(name = "almacen_3")
    private Integer almacen3;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = "Activo";
        }
        if (almacen1 == null) {
            almacen1 = 0;
        }
        if (almacen2 == null) {
            almacen2 = 0;
        }
        if (almacen3 == null) {
            almacen3 = 0;
        }
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getCodInventario() {
        return codInventario;
    }

    public void setCodInventario(String codInventario) {
        this.codInventario = codInventario;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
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

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getDescArea() {
        return descArea;
    }

    public void setDescArea(String descArea) {
        this.descArea = descArea;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getAlmacen1() {
        return almacen1;
    }

    public void setAlmacen1(Integer almacen1) {
        this.almacen1 = almacen1;
    }

    public Integer getAlmacen2() {
        return almacen2;
    }

    public void setAlmacen2(Integer almacen2) {
        this.almacen2 = almacen2;
    }

    public Integer getAlmacen3() {
        return almacen3;
    }

    public void setAlmacen3(Integer almacen3) {
        this.almacen3 = almacen3;
    }
}
