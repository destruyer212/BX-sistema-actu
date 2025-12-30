package com.factura.sistemafactura.dto.pdf;

import java.util.ArrayList;
import java.util.List;

public class DocumentPdfDTO {

    private EmisorDTO emisor;
    private DocumentoDTO documento;
    private ClienteDTO cliente;
    private List<ItemDTO> items = new ArrayList<>();
    private TotalesDTO totales;
    private String totalEnLetras;
    private String hashTexto;
    private String hashTextoCorto;
    private String qrDataUri;
    private String legalTexto;
    private String vendedor;
    private String creadoPor;
    private String aprobadoPor;

    public EmisorDTO getEmisor() {
        return emisor;
    }

    public void setEmisor(EmisorDTO emisor) {
        this.emisor = emisor;
    }

    public DocumentoDTO getDocumento() {
        return documento;
    }

    public void setDocumento(DocumentoDTO documento) {
        this.documento = documento;
    }

    public ClienteDTO getCliente() {
        return cliente;
    }

    public void setCliente(ClienteDTO cliente) {
        this.cliente = cliente;
    }

    public List<ItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ItemDTO> items) {
        this.items = items;
    }

    public TotalesDTO getTotales() {
        return totales;
    }

    public void setTotales(TotalesDTO totales) {
        this.totales = totales;
    }

    public String getTotalEnLetras() {
        return totalEnLetras;
    }

    public void setTotalEnLetras(String totalEnLetras) {
        this.totalEnLetras = totalEnLetras;
    }

    public String getHashTexto() {
        return hashTexto;
    }

    public void setHashTexto(String hashTexto) {
        this.hashTexto = hashTexto;
    }

    public String getHashTextoCorto() {
        return hashTextoCorto;
    }

    public void setHashTextoCorto(String hashTextoCorto) {
        this.hashTextoCorto = hashTextoCorto;
    }

    public String getQrDataUri() {
        return qrDataUri;
    }

    public void setQrDataUri(String qrDataUri) {
        this.qrDataUri = qrDataUri;
    }

    public String getLegalTexto() {
        return legalTexto;
    }

    public void setLegalTexto(String legalTexto) {
        this.legalTexto = legalTexto;
    }

    public String getVendedor() {
        return vendedor;
    }

    public void setVendedor(String vendedor) {
        this.vendedor = vendedor;
    }

    public String getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(String creadoPor) {
        this.creadoPor = creadoPor;
    }

    public String getAprobadoPor() {
        return aprobadoPor;
    }

    public void setAprobadoPor(String aprobadoPor) {
        this.aprobadoPor = aprobadoPor;
    }

    public static class EmisorDTO {
        private String ruc;
        private String razonSocial;
        private String direccion;
        private String correo;
        private String celular;
        private String cuentasPagoTexto;

        public String getRuc() {
            return ruc;
        }

        public void setRuc(String ruc) {
            this.ruc = ruc;
        }

        public String getRazonSocial() {
            return razonSocial;
        }

        public void setRazonSocial(String razonSocial) {
            this.razonSocial = razonSocial;
        }

        public String getDireccion() {
            return direccion;
        }

        public void setDireccion(String direccion) {
            this.direccion = direccion;
        }

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }

        public String getCelular() {
            return celular;
        }

        public void setCelular(String celular) {
            this.celular = celular;
        }

        public String getCuentasPagoTexto() {
            return cuentasPagoTexto;
        }

        public void setCuentasPagoTexto(String cuentasPagoTexto) {
            this.cuentasPagoTexto = cuentasPagoTexto;
        }
    }

    public static class DocumentoDTO {
        private String tipoCodigo;
        private String tipoTexto;
        private String serie;
        private String correlativo;
        private String numero;
        private String fechaEmision;
        private String moneda;
        private String formaPago;

        public String getTipoCodigo() {
            return tipoCodigo;
        }

        public void setTipoCodigo(String tipoCodigo) {
            this.tipoCodigo = tipoCodigo;
        }

        public String getTipoTexto() {
            return tipoTexto;
        }

        public void setTipoTexto(String tipoTexto) {
            this.tipoTexto = tipoTexto;
        }

        public String getSerie() {
            return serie;
        }

        public void setSerie(String serie) {
            this.serie = serie;
        }

        public String getCorrelativo() {
            return correlativo;
        }

        public void setCorrelativo(String correlativo) {
            this.correlativo = correlativo;
        }

        public String getNumero() {
            return numero;
        }

        public void setNumero(String numero) {
            this.numero = numero;
        }

        public String getFechaEmision() {
            return fechaEmision;
        }

        public void setFechaEmision(String fechaEmision) {
            this.fechaEmision = fechaEmision;
        }

        public String getMoneda() {
            return moneda;
        }

        public void setMoneda(String moneda) {
            this.moneda = moneda;
        }

        public String getFormaPago() {
            return formaPago;
        }

        public void setFormaPago(String formaPago) {
            this.formaPago = formaPago;
        }
    }

    public static class ClienteDTO {
        private String tipoDoc;
        private String numDoc;
        private String razonSocial;
        private String direccion;

        public String getTipoDoc() {
            return tipoDoc;
        }

        public void setTipoDoc(String tipoDoc) {
            this.tipoDoc = tipoDoc;
        }

        public String getNumDoc() {
            return numDoc;
        }

        public void setNumDoc(String numDoc) {
            this.numDoc = numDoc;
        }

        public String getRazonSocial() {
            return razonSocial;
        }

        public void setRazonSocial(String razonSocial) {
            this.razonSocial = razonSocial;
        }

        public String getDireccion() {
            return direccion;
        }

        public void setDireccion(String direccion) {
            this.direccion = direccion;
        }
    }

    public static class ItemDTO {
        private String cantidad;
        private String descripcion;
        private String precioUnitario;
        private String descuento;
        private String totalItem;

        public String getCantidad() {
            return cantidad;
        }

        public void setCantidad(String cantidad) {
            this.cantidad = cantidad;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getPrecioUnitario() {
            return precioUnitario;
        }

        public void setPrecioUnitario(String precioUnitario) {
            this.precioUnitario = precioUnitario;
        }

        public String getDescuento() {
            return descuento;
        }

        public void setDescuento(String descuento) {
            this.descuento = descuento;
        }

        public String getTotalItem() {
            return totalItem;
        }

        public void setTotalItem(String totalItem) {
            this.totalItem = totalItem;
        }
    }

    public static class TotalesDTO {
        private String subtotal;
        private String igv;
        private String total;

        public String getSubtotal() {
            return subtotal;
        }

        public void setSubtotal(String subtotal) {
            this.subtotal = subtotal;
        }

        public String getIgv() {
            return igv;
        }

        public void setIgv(String igv) {
            this.igv = igv;
        }

        public String getTotal() {
            return total;
        }

        public void setTotal(String total) {
            this.total = total;
        }
    }
}
