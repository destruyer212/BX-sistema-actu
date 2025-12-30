package com.factura.sistemafactura.dto.almacen.productos;

import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductoResponse {
    private Long id;
    private String codigoInventario;
    private String nombre;
    private String detalle;
    private String categoriaNombre;
    private Long categoriaId;
    private Long marcaId;
    private String marcaNombre;
    private Long modeloId;
    private String modeloNombre;
    private String estado;
    private BigDecimal precioUnitario;
    private BigDecimal precioCompra;
    private BigDecimal precioMayor;
    private BigDecimal precioPreferencial;
    private BigDecimal precioOferta;
    private BigDecimal precioR;
    private Integer stockAlmacen1;
    private Integer stockAlmacen2;
    private Integer stockAlmacen3;
    private Integer stockTotal;
    private LocalDateTime fechaCreacion;
    private String foto;
    private String tipoIgv;
    private Boolean afectoIgv;
    private Boolean puedeEditarIgv;
    private Boolean bloqueoTipoIgv;
    private MotivoBloqueoTipoIgv motivoBloqueoTipoIgv;

    public static ProductoResponse from(Producto producto, Integer stock1, Integer stock2, Integer stock3) {
        ProductoResponse dto = new ProductoResponse();
        dto.id = producto.getId();
        dto.codigoInventario = producto.getCodigoInventario();
        dto.nombre = producto.getNombre();
        dto.detalle = producto.getDetalle();
        dto.categoriaId = producto.getCategoria() != null ? producto.getCategoria().getId() : null;
        dto.categoriaNombre = producto.getCategoria() != null ? producto.getCategoria().getNombre() : null;
        dto.modeloId = producto.getModelo() != null ? producto.getModelo().getId() : null;
        dto.modeloNombre = producto.getModelo() != null ? producto.getModelo().getNombre() : null;
        dto.marcaId = producto.getModelo() != null && producto.getModelo().getMarca() != null
                ? producto.getModelo().getMarca().getId()
                : null;
        dto.marcaNombre = producto.getModelo() != null && producto.getModelo().getMarca() != null
                ? producto.getModelo().getMarca().getNombre()
                : null;
        dto.estado = producto.getEstado() != null ? (producto.getEstado() == EstadoRegistro.ACTIVO ? "Activo" : "Inactivo") : null;
        dto.precioUnitario = producto.getPrecioUnitario();
        dto.precioCompra = producto.getPrecioCompra();
        dto.precioMayor = producto.getPrecioMayor();
        dto.precioPreferencial = producto.getPrecioPreferencial();
        dto.precioOferta = producto.getPrecioOferta();
        dto.precioR = producto.getPrecioR();
        dto.stockAlmacen1 = stock1;
        dto.stockAlmacen2 = stock2;
        dto.stockAlmacen3 = stock3;
        int s1 = stock1 != null ? stock1 : 0;
        int s2 = stock2 != null ? stock2 : 0;
        int s3 = stock3 != null ? stock3 : 0;
        dto.stockTotal = s1 + s2 + s3;
        dto.fechaCreacion = producto.getFechaCreacion();
        dto.foto = producto.getFoto();
        dto.tipoIgv = producto.getTipoIgv() != null ? producto.getTipoIgv().name() : null;
        dto.afectoIgv = producto.getAfectoIgv();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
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

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public void setCategoriaNombre(String categoriaNombre) {
        this.categoriaNombre = categoriaNombre;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public Long getMarcaId() {
        return marcaId;
    }

    public void setMarcaId(Long marcaId) {
        this.marcaId = marcaId;
    }

    public String getMarcaNombre() {
        return marcaNombre;
    }

    public void setMarcaNombre(String marcaNombre) {
        this.marcaNombre = marcaNombre;
    }

    public Long getModeloId() {
        return modeloId;
    }

    public void setModeloId(Long modeloId) {
        this.modeloId = modeloId;
    }

    public String getModeloNombre() {
        return modeloNombre;
    }

    public void setModeloNombre(String modeloNombre) {
        this.modeloNombre = modeloNombre;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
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

    public BigDecimal getPrecioR() {
        return precioR;
    }

    public void setPrecioR(BigDecimal precioR) {
        this.precioR = precioR;
    }

    public Integer getStockAlmacen1() {
        return stockAlmacen1;
    }

    public void setStockAlmacen1(Integer stockAlmacen1) {
        this.stockAlmacen1 = stockAlmacen1;
    }

    public Integer getStockAlmacen2() {
        return stockAlmacen2;
    }

    public void setStockAlmacen2(Integer stockAlmacen2) {
        this.stockAlmacen2 = stockAlmacen2;
    }

    public Integer getStockAlmacen3() {
        return stockAlmacen3;
    }

    public void setStockAlmacen3(Integer stockAlmacen3) {
        this.stockAlmacen3 = stockAlmacen3;
    }

    public Integer getStockTotal() {
        return stockTotal;
    }

    public void setStockTotal(Integer stockTotal) {
        this.stockTotal = stockTotal;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public String getTipoIgv() {
        return tipoIgv;
    }

    public void setTipoIgv(String tipoIgv) {
        this.tipoIgv = tipoIgv;
    }

    public Boolean getAfectoIgv() {
        return afectoIgv;
    }

    public void setAfectoIgv(Boolean afectoIgv) {
        this.afectoIgv = afectoIgv;
    }

    public Boolean getPuedeEditarIgv() {
        return puedeEditarIgv;
    }

    public void setPuedeEditarIgv(Boolean puedeEditarIgv) {
        this.puedeEditarIgv = puedeEditarIgv;
    }

    public Boolean getBloqueoTipoIgv() {
        return bloqueoTipoIgv;
    }

    public void setBloqueoTipoIgv(Boolean bloqueoTipoIgv) {
        this.bloqueoTipoIgv = bloqueoTipoIgv;
    }

    public MotivoBloqueoTipoIgv getMotivoBloqueoTipoIgv() {
        return motivoBloqueoTipoIgv;
    }

    public void setMotivoBloqueoTipoIgv(MotivoBloqueoTipoIgv motivoBloqueoTipoIgv) {
        this.motivoBloqueoTipoIgv = motivoBloqueoTipoIgv;
    }
}
