package com.factura.sistemafactura.entity.comprobanteAntiguo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.IdClass;
import javax.persistence.Table;

@Entity
@Table(name = "comprobantes_detalle_export", schema = "kevinPruebas")
@IdClass(ComprobanteDetalleExport.ComprobanteDetalleExportId.class)
public class ComprobanteDetalleExport {

    @Id
    @Column(name = "comprobanteId")
    private Integer comprobanteId;

    @Column(name = "serieComprob", length = 45)
    private String serieComprob;

    @Column(name = "numComprob", length = 45)
    private String numComprob;

    @Column(name = "fecha_emision")
    private LocalDateTime fechaEmision;

    @Id
    @Column(name = "numItem")
    private Integer numItem;

    @Column(name = "productoId")
    private Integer productoId;

    @Column(name = "descripcion_item", length = 400)
    private String descripcionItem;

    @Column(name = "codInventario", length = 45)
    private String codInventario;

    @Column(name = "cantItem")
    private Integer cantItem;

    @Column(name = "precioUniItemSinIgv", precision = 12, scale = 6)
    private BigDecimal precioUniItemSinIgv;

    @Column(name = "igvItem", precision = 12, scale = 2)
    private BigDecimal igvItem;

    @Column(name = "precioUniItem", precision = 10, scale = 2)
    private BigDecimal precioUniItem;

    @Column(name = "subTotalItem", precision = 12, scale = 6)
    private BigDecimal subTotalItem;

    @Column(name = "igvTotalItem", precision = 12, scale = 6)
    private BigDecimal igvTotalItem;

    @Column(name = "totalItem", precision = 10, scale = 2)
    private BigDecimal totalItem;

    public Integer getComprobanteId() {
        return comprobanteId;
    }

    public void setComprobanteId(Integer comprobanteId) {
        this.comprobanteId = comprobanteId;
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

    public Integer getNumItem() {
        return numItem;
    }

    public void setNumItem(Integer numItem) {
        this.numItem = numItem;
    }

    public Integer getProductoId() {
        return productoId;
    }

    public void setProductoId(Integer productoId) {
        this.productoId = productoId;
    }

    public String getDescripcionItem() {
        return descripcionItem;
    }

    public void setDescripcionItem(String descripcionItem) {
        this.descripcionItem = descripcionItem;
    }

    public String getCodInventario() {
        return codInventario;
    }

    public void setCodInventario(String codInventario) {
        this.codInventario = codInventario;
    }

    public Integer getCantItem() {
        return cantItem;
    }

    public void setCantItem(Integer cantItem) {
        this.cantItem = cantItem;
    }

    public BigDecimal getPrecioUniItemSinIgv() {
        return precioUniItemSinIgv;
    }

    public void setPrecioUniItemSinIgv(BigDecimal precioUniItemSinIgv) {
        this.precioUniItemSinIgv = precioUniItemSinIgv;
    }

    public BigDecimal getIgvItem() {
        return igvItem;
    }

    public void setIgvItem(BigDecimal igvItem) {
        this.igvItem = igvItem;
    }

    public BigDecimal getPrecioUniItem() {
        return precioUniItem;
    }

    public void setPrecioUniItem(BigDecimal precioUniItem) {
        this.precioUniItem = precioUniItem;
    }

    public BigDecimal getSubTotalItem() {
        return subTotalItem;
    }

    public void setSubTotalItem(BigDecimal subTotalItem) {
        this.subTotalItem = subTotalItem;
    }

    public BigDecimal getIgvTotalItem() {
        return igvTotalItem;
    }

    public void setIgvTotalItem(BigDecimal igvTotalItem) {
        this.igvTotalItem = igvTotalItem;
    }

    public BigDecimal getTotalItem() {
        return totalItem;
    }

    public void setTotalItem(BigDecimal totalItem) {
        this.totalItem = totalItem;
    }

    public static class ComprobanteDetalleExportId implements Serializable {

        private static final long serialVersionUID = 1L;

        private Integer comprobanteId;
        private Integer numItem;

        public Integer getComprobanteId() {
            return comprobanteId;
        }

        public void setComprobanteId(Integer comprobanteId) {
            this.comprobanteId = comprobanteId;
        }

        public Integer getNumItem() {
            return numItem;
        }

        public void setNumItem(Integer numItem) {
            this.numItem = numItem;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            ComprobanteDetalleExportId that = (ComprobanteDetalleExportId) o;
            return Objects.equals(comprobanteId, that.comprobanteId)
                    && Objects.equals(numItem, that.numItem);
        }

        @Override
        public int hashCode() {
            return Objects.hash(comprobanteId, numItem);
        }
    }
}
