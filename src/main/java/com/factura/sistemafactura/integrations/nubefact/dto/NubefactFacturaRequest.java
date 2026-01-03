package com.factura.sistemafactura.integrations.nubefact.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO principal del comprobante que se envia a Nubefact.
 */
public class NubefactFacturaRequest {

    private String operacion; // generar_comprobante
    private Integer tipo_de_comprobante; // 1 factura, 2 boleta
    private String serie; // serie del CPE
    private Integer numero; // correlativo
    private Integer sunat_transaction = 1; // tipo operacion

    private Integer cliente_tipo_de_documento; // 1 DNI, 6 RUC
    private String cliente_numero_de_documento; // numero doc
    private String cliente_denominacion; // razon o nombres
    private String cliente_direccion; // direccion fiscal
    private String cliente_email = ""; // email principal
    private String cliente_email_1 = ""; // email extra
    private String cliente_email_2 = ""; // email extra

    private String fecha_de_emision; // dd-MM-yyyy
    private String fecha_de_vencimiento = ""; // dd-MM-yyyy
    private Integer moneda = 1; // 1 PEN
    private String tipo_de_cambio = ""; // opcional
    private BigDecimal porcentaje_de_igv; // porcentaje IGV
    private String descuento_global = ""; // opcional
    private String total_descuento = ""; // opcional
    private String total_anticipo = ""; // opcional

    private BigDecimal total_gravada; // base gravada
    private String total_inafecta = ""; // opcional
    private String total_exonerada = ""; // opcional
    private BigDecimal total_igv; // IGV total
    private String total_gratuita = ""; // opcional
    private String total_otros_cargos = ""; // opcional
    private BigDecimal total; // total final
    private String percepcion_tipo = ""; // opcional
    private String percepcion_base_imponible = ""; // opcional
    private String total_percepcion = ""; // opcional
    private String total_incluido_percepcion = ""; // opcional
    private String retencion_tipo = ""; // opcional
    private String retencion_base_imponible = ""; // opcional
    private String total_retencion = ""; // opcional
    private String total_impuestos_bolsas = ""; // opcional
    private Boolean detraccion = false; // opcional
    private String observaciones = ""; // glosa
    private String documento_que_se_modifica_tipo = ""; // notas
    private String documento_que_se_modifica_serie = ""; // notas
    private String documento_que_se_modifica_numero = ""; // notas
    private String tipo_de_nota_de_credito = ""; // notas
    private String tipo_de_nota_de_debito = ""; // notas
    private Boolean enviar_automaticamente_a_la_sunat = true; // enviar SUNAT
    private Boolean enviar_automaticamente_al_cliente = false; // enviar cliente
    private String condiciones_de_pago = ""; // opcional
    private String medio_de_pago = ""; // opcional
    private String placa_vehiculo = ""; // opcional
    private String orden_compra_servicio = ""; // opcional
    private String formato_de_pdf = ""; // opcional
    private String generado_por_contingencia = ""; // opcional
    private String bienes_region_selva = ""; // opcional
    private String servicios_region_selva = ""; // opcional

    private List<NubefactItemRequest> items; // detalle
    private List<NubefactVentaCreditoRequest> venta_al_credito; // cuotas

    // Devuelve el valor de operacion.
    public String getOperacion() {
        return operacion;
    }

    // Asigna el valor de operacion.
    public void setOperacion(String operacion) {
        this.operacion = operacion;
    }

    // Devuelve el valor de tipo_de_comprobante.
    public Integer getTipo_de_comprobante() {
        return tipo_de_comprobante;
    }

    // Asigna el valor de tipo_de_comprobante.
    public void setTipo_de_comprobante(Integer tipo_de_comprobante) {
        this.tipo_de_comprobante = tipo_de_comprobante;
    }

    // Devuelve el valor de serie.
    public String getSerie() {
        return serie;
    }

    // Asigna el valor de serie.
    public void setSerie(String serie) {
        this.serie = serie;
    }

    // Devuelve el valor de numero.
    public Integer getNumero() {
        return numero;
    }

    // Asigna el valor de numero.
    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    // Devuelve el valor de sunat_transaction.
    public Integer getSunat_transaction() {
        return sunat_transaction;
    }

    // Asigna el valor de sunat_transaction.
    public void setSunat_transaction(Integer sunat_transaction) {
        this.sunat_transaction = sunat_transaction;
    }

    // Devuelve el valor de cliente_tipo_de_documento.
    public Integer getCliente_tipo_de_documento() {
        return cliente_tipo_de_documento;
    }

    // Asigna el valor de cliente_tipo_de_documento.
    public void setCliente_tipo_de_documento(Integer cliente_tipo_de_documento) {
        this.cliente_tipo_de_documento = cliente_tipo_de_documento;
    }

    // Devuelve el valor de cliente_numero_de_documento.
    public String getCliente_numero_de_documento() {
        return cliente_numero_de_documento;
    }

    // Asigna el valor de cliente_numero_de_documento.
    public void setCliente_numero_de_documento(String cliente_numero_de_documento) {
        this.cliente_numero_de_documento = cliente_numero_de_documento;
    }

    // Devuelve el valor de cliente_denominacion.
    public String getCliente_denominacion() {
        return cliente_denominacion;
    }

    // Asigna el valor de cliente_denominacion.
    public void setCliente_denominacion(String cliente_denominacion) {
        this.cliente_denominacion = cliente_denominacion;
    }

    // Devuelve el valor de cliente_direccion.
    public String getCliente_direccion() {
        return cliente_direccion;
    }

    // Asigna el valor de cliente_direccion.
    public void setCliente_direccion(String cliente_direccion) {
        this.cliente_direccion = cliente_direccion;
    }

    // Devuelve el valor de cliente_email.
    public String getCliente_email() {
        return cliente_email;
    }

    // Asigna el valor de cliente_email.
    public void setCliente_email(String cliente_email) {
        this.cliente_email = cliente_email;
    }

    // Devuelve el valor de cliente_email_1.
    public String getCliente_email_1() {
        return cliente_email_1;
    }

    // Asigna el valor de cliente_email_1.
    public void setCliente_email_1(String cliente_email_1) {
        this.cliente_email_1 = cliente_email_1;
    }

    // Devuelve el valor de cliente_email_2.
    public String getCliente_email_2() {
        return cliente_email_2;
    }

    // Asigna el valor de cliente_email_2.
    public void setCliente_email_2(String cliente_email_2) {
        this.cliente_email_2 = cliente_email_2;
    }

    // Devuelve el valor de fecha_de_emision.
    public String getFecha_de_emision() {
        return fecha_de_emision;
    }

    // Asigna el valor de fecha_de_emision.
    public void setFecha_de_emision(String fecha_de_emision) {
        this.fecha_de_emision = fecha_de_emision;
    }

    // Devuelve el valor de fecha_de_vencimiento.
    public String getFecha_de_vencimiento() {
        return fecha_de_vencimiento;
    }

    // Asigna el valor de fecha_de_vencimiento.
    public void setFecha_de_vencimiento(String fecha_de_vencimiento) {
        this.fecha_de_vencimiento = fecha_de_vencimiento;
    }

    // Devuelve el valor de moneda.
    public Integer getMoneda() {
        return moneda;
    }

    // Asigna el valor de moneda.
    public void setMoneda(Integer moneda) {
        this.moneda = moneda;
    }

    // Devuelve el valor de tipo_de_cambio.
    public String getTipo_de_cambio() {
        return tipo_de_cambio;
    }

    // Asigna el valor de tipo_de_cambio.
    public void setTipo_de_cambio(String tipo_de_cambio) {
        this.tipo_de_cambio = tipo_de_cambio;
    }

    // Devuelve el valor de porcentaje_de_igv.
    public BigDecimal getPorcentaje_de_igv() {
        return porcentaje_de_igv;
    }

    // Asigna el valor de porcentaje_de_igv.
    public void setPorcentaje_de_igv(BigDecimal porcentaje_de_igv) {
        this.porcentaje_de_igv = porcentaje_de_igv;
    }

    // Devuelve el valor de descuento_global.
    public String getDescuento_global() {
        return descuento_global;
    }

    // Asigna el valor de descuento_global.
    public void setDescuento_global(String descuento_global) {
        this.descuento_global = descuento_global;
    }

    // Devuelve el valor de total_descuento.
    public String getTotal_descuento() {
        return total_descuento;
    }

    // Asigna el valor de total_descuento.
    public void setTotal_descuento(String total_descuento) {
        this.total_descuento = total_descuento;
    }

    // Devuelve el valor de total_anticipo.
    public String getTotal_anticipo() {
        return total_anticipo;
    }

    // Asigna el valor de total_anticipo.
    public void setTotal_anticipo(String total_anticipo) {
        this.total_anticipo = total_anticipo;
    }

    // Devuelve el valor de total_gravada.
    public BigDecimal getTotal_gravada() {
        return total_gravada;
    }

    // Asigna el valor de total_gravada.
    public void setTotal_gravada(BigDecimal total_gravada) {
        this.total_gravada = total_gravada;
    }

    // Devuelve el valor de total_inafecta.
    public String getTotal_inafecta() {
        return total_inafecta;
    }

    // Asigna el valor de total_inafecta.
    public void setTotal_inafecta(String total_inafecta) {
        this.total_inafecta = total_inafecta;
    }

    // Devuelve el valor de total_exonerada.
    public String getTotal_exonerada() {
        return total_exonerada;
    }

    // Asigna el valor de total_exonerada.
    public void setTotal_exonerada(String total_exonerada) {
        this.total_exonerada = total_exonerada;
    }

    // Devuelve el valor de total_igv.
    public BigDecimal getTotal_igv() {
        return total_igv;
    }

    // Asigna el valor de total_igv.
    public void setTotal_igv(BigDecimal total_igv) {
        this.total_igv = total_igv;
    }

    // Devuelve el valor de total_gratuita.
    public String getTotal_gratuita() {
        return total_gratuita;
    }

    // Asigna el valor de total_gratuita.
    public void setTotal_gratuita(String total_gratuita) {
        this.total_gratuita = total_gratuita;
    }

    // Devuelve el valor de total_otros_cargos.
    public String getTotal_otros_cargos() {
        return total_otros_cargos;
    }

    // Asigna el valor de total_otros_cargos.
    public void setTotal_otros_cargos(String total_otros_cargos) {
        this.total_otros_cargos = total_otros_cargos;
    }

    // Devuelve el valor de total.
    public BigDecimal getTotal() {
        return total;
    }

    // Asigna el valor de total.
    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    // Devuelve el valor de percepcion_tipo.
    public String getPercepcion_tipo() {
        return percepcion_tipo;
    }

    // Asigna el valor de percepcion_tipo.
    public void setPercepcion_tipo(String percepcion_tipo) {
        this.percepcion_tipo = percepcion_tipo;
    }

    // Devuelve el valor de percepcion_base_imponible.
    public String getPercepcion_base_imponible() {
        return percepcion_base_imponible;
    }

    // Asigna el valor de percepcion_base_imponible.
    public void setPercepcion_base_imponible(String percepcion_base_imponible) {
        this.percepcion_base_imponible = percepcion_base_imponible;
    }

    // Devuelve el valor de total_percepcion.
    public String getTotal_percepcion() {
        return total_percepcion;
    }

    // Asigna el valor de total_percepcion.
    public void setTotal_percepcion(String total_percepcion) {
        this.total_percepcion = total_percepcion;
    }

    // Devuelve el valor de total_incluido_percepcion.
    public String getTotal_incluido_percepcion() {
        return total_incluido_percepcion;
    }

    // Asigna el valor de total_incluido_percepcion.
    public void setTotal_incluido_percepcion(String total_incluido_percepcion) {
        this.total_incluido_percepcion = total_incluido_percepcion;
    }

    // Devuelve el valor de retencion_tipo.
    public String getRetencion_tipo() {
        return retencion_tipo;
    }

    // Asigna el valor de retencion_tipo.
    public void setRetencion_tipo(String retencion_tipo) {
        this.retencion_tipo = retencion_tipo;
    }

    // Devuelve el valor de retencion_base_imponible.
    public String getRetencion_base_imponible() {
        return retencion_base_imponible;
    }

    // Asigna el valor de retencion_base_imponible.
    public void setRetencion_base_imponible(String retencion_base_imponible) {
        this.retencion_base_imponible = retencion_base_imponible;
    }

    // Devuelve el valor de total_retencion.
    public String getTotal_retencion() {
        return total_retencion;
    }

    // Asigna el valor de total_retencion.
    public void setTotal_retencion(String total_retencion) {
        this.total_retencion = total_retencion;
    }

    // Devuelve el valor de total_impuestos_bolsas.
    public String getTotal_impuestos_bolsas() {
        return total_impuestos_bolsas;
    }

    // Asigna el valor de total_impuestos_bolsas.
    public void setTotal_impuestos_bolsas(String total_impuestos_bolsas) {
        this.total_impuestos_bolsas = total_impuestos_bolsas;
    }

    // Devuelve el valor de detraccion.
    public Boolean getDetraccion() {
        return detraccion;
    }

    // Asigna el valor de detraccion.
    public void setDetraccion(Boolean detraccion) {
        this.detraccion = detraccion;
    }

    // Devuelve el valor de observaciones.
    public String getObservaciones() {
        return observaciones;
    }

    // Asigna el valor de observaciones.
    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    // Devuelve el valor de documento_que_se_modifica_tipo.
    public String getDocumento_que_se_modifica_tipo() {
        return documento_que_se_modifica_tipo;
    }

    // Asigna el valor de documento_que_se_modifica_tipo.
    public void setDocumento_que_se_modifica_tipo(String documento_que_se_modifica_tipo) {
        this.documento_que_se_modifica_tipo = documento_que_se_modifica_tipo;
    }

    // Devuelve el valor de documento_que_se_modifica_serie.
    public String getDocumento_que_se_modifica_serie() {
        return documento_que_se_modifica_serie;
    }

    // Asigna el valor de documento_que_se_modifica_serie.
    public void setDocumento_que_se_modifica_serie(String documento_que_se_modifica_serie) {
        this.documento_que_se_modifica_serie = documento_que_se_modifica_serie;
    }

    // Devuelve el valor de documento_que_se_modifica_numero.
    public String getDocumento_que_se_modifica_numero() {
        return documento_que_se_modifica_numero;
    }

    // Asigna el valor de documento_que_se_modifica_numero.
    public void setDocumento_que_se_modifica_numero(String documento_que_se_modifica_numero) {
        this.documento_que_se_modifica_numero = documento_que_se_modifica_numero;
    }

    // Devuelve el valor de tipo_de_nota_de_credito.
    public String getTipo_de_nota_de_credito() {
        return tipo_de_nota_de_credito;
    }

    // Asigna el valor de tipo_de_nota_de_credito.
    public void setTipo_de_nota_de_credito(String tipo_de_nota_de_credito) {
        this.tipo_de_nota_de_credito = tipo_de_nota_de_credito;
    }

    // Devuelve el valor de tipo_de_nota_de_debito.
    public String getTipo_de_nota_de_debito() {
        return tipo_de_nota_de_debito;
    }

    // Asigna el valor de tipo_de_nota_de_debito.
    public void setTipo_de_nota_de_debito(String tipo_de_nota_de_debito) {
        this.tipo_de_nota_de_debito = tipo_de_nota_de_debito;
    }

    // Devuelve el valor de enviar_automaticamente_a_la_sunat.
    public Boolean getEnviar_automaticamente_a_la_sunat() {
        return enviar_automaticamente_a_la_sunat;
    }

    // Asigna el valor de enviar_automaticamente_a_la_sunat.
    public void setEnviar_automaticamente_a_la_sunat(Boolean enviar_automaticamente_a_la_sunat) {
        this.enviar_automaticamente_a_la_sunat = enviar_automaticamente_a_la_sunat;
    }

    // Devuelve el valor de enviar_automaticamente_al_cliente.
    public Boolean getEnviar_automaticamente_al_cliente() {
        return enviar_automaticamente_al_cliente;
    }

    // Asigna el valor de enviar_automaticamente_al_cliente.
    public void setEnviar_automaticamente_al_cliente(Boolean enviar_automaticamente_al_cliente) {
        this.enviar_automaticamente_al_cliente = enviar_automaticamente_al_cliente;
    }

    // Devuelve el valor de condiciones_de_pago.
    public String getCondiciones_de_pago() {
        return condiciones_de_pago;
    }

    // Asigna el valor de condiciones_de_pago.
    public void setCondiciones_de_pago(String condiciones_de_pago) {
        this.condiciones_de_pago = condiciones_de_pago;
    }

    // Devuelve el valor de medio_de_pago.
    public String getMedio_de_pago() {
        return medio_de_pago;
    }

    // Asigna el valor de medio_de_pago.
    public void setMedio_de_pago(String medio_de_pago) {
        this.medio_de_pago = medio_de_pago;
    }

    // Devuelve el valor de placa_vehiculo.
    public String getPlaca_vehiculo() {
        return placa_vehiculo;
    }

    // Asigna el valor de placa_vehiculo.
    public void setPlaca_vehiculo(String placa_vehiculo) {
        this.placa_vehiculo = placa_vehiculo;
    }

    // Devuelve el valor de orden_compra_servicio.
    public String getOrden_compra_servicio() {
        return orden_compra_servicio;
    }

    // Asigna el valor de orden_compra_servicio.
    public void setOrden_compra_servicio(String orden_compra_servicio) {
        this.orden_compra_servicio = orden_compra_servicio;
    }

    // Devuelve el valor de formato_de_pdf.
    public String getFormato_de_pdf() {
        return formato_de_pdf;
    }

    // Asigna el valor de formato_de_pdf.
    public void setFormato_de_pdf(String formato_de_pdf) {
        this.formato_de_pdf = formato_de_pdf;
    }

    // Devuelve el valor de generado_por_contingencia.
    public String getGenerado_por_contingencia() {
        return generado_por_contingencia;
    }

    // Asigna el valor de generado_por_contingencia.
    public void setGenerado_por_contingencia(String generado_por_contingencia) {
        this.generado_por_contingencia = generado_por_contingencia;
    }

    // Devuelve el valor de bienes_region_selva.
    public String getBienes_region_selva() {
        return bienes_region_selva;
    }

    // Asigna el valor de bienes_region_selva.
    public void setBienes_region_selva(String bienes_region_selva) {
        this.bienes_region_selva = bienes_region_selva;
    }

    // Devuelve el valor de servicios_region_selva.
    public String getServicios_region_selva() {
        return servicios_region_selva;
    }

    // Asigna el valor de servicios_region_selva.
    public void setServicios_region_selva(String servicios_region_selva) {
        this.servicios_region_selva = servicios_region_selva;
    }

    // Devuelve el valor de items.
    public List<NubefactItemRequest> getItems() {
        return items;
    }

    // Asigna el valor de items.
    public void setItems(List<NubefactItemRequest> items) {
        this.items = items;
    }

    // Devuelve el valor de venta_al_credito.
    public List<NubefactVentaCreditoRequest> getVenta_al_credito() {
        return venta_al_credito;
    }

    // Asigna el valor de venta_al_credito.
    public void setVenta_al_credito(List<NubefactVentaCreditoRequest> venta_al_credito) {
        this.venta_al_credito = venta_al_credito;
    }
}
