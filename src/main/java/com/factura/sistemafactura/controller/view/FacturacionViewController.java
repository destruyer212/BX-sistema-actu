package com.factura.sistemafactura.controller.view;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/facturacion")
public class FacturacionViewController {

    @GetMapping
    public String facturacionHome() {
        return "forward:/frontend/pages/facturacion/comprobantes/FacturasBoletas.html";
    }

    @GetMapping("/notas-pedido")
    public String notasPedido() {
        return "redirect:/nota-pedido";
    }

    @GetMapping("/comprobantes")
    public String comprobantes() {
        return "forward:/frontend/pages/facturacion/comprobantes/FacturasBoletas.html";
    }

    @GetMapping("/guias-remision")
    public String guiasRemision() {
        return "redirect:/guia-remision";
    }

    @GetMapping("/conductores")
    public String conductores() {
        return "forward:/frontend/pages/conductores/index.html";
    }

    @GetMapping("/sunat")
    public String sunat() {
        return "redirect:/sunat";
    }

    @GetMapping("/pedidos")
    public String pedidos() {
        return "redirect:/nota-pedido";
    }

    @GetMapping("/pedidos/v2")
    public String pedidosV2() {
        return "redirect:/nota-pedido";
    }

    @GetMapping("/borradores")
    public String borradores() {
        return "forward:/frontend/pages/facturacion/borradores/index.html";
    }

    @GetMapping("/aceptados-sunat")
    public String aceptadosSunat() {
        return "forward:/frontend/pages/facturacion/aceptados_sunat/index.html";
    }

    @GetMapping("/aceptados-sunat/{id}/xml")
    public String aceptadosSunatXml(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/aceptados_sunat/xml.html";
    }

    @GetMapping("/aceptados-sunat/{id}/json")
    public String aceptadosSunatJson(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/aceptados_sunat/json.html";
    }

    @GetMapping("/bajas-sunat")
    public String bajasSunat() {
        return "forward:/frontend/pages/facturacion/bajas_sunat/index.html";
    }

    @GetMapping("/bajas-sunat/{id}/xml")
    public String bajasSunatXml(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/bajas_sunat/xml.html";
    }

    @GetMapping("/bajas-sunat/{id}/json")
    public String bajasSunatJson(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/bajas_sunat/json.html";
    }

    @GetMapping("/notas-credito-aceptadas-sunat")
    public String notasCreditoAceptadasSunat() {
        return "forward:/frontend/pages/facturacion/notas_credito_aceptadas_sunat/index.html";
    }

    @GetMapping("/notas-credito-aceptadas-sunat/{id}/xml")
    public String notasCreditoAceptadasSunatXml(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/notas_credito_aceptadas_sunat/xml.html";
    }

    @GetMapping("/notas-credito-aceptadas-sunat/{id}/json")
    public String notasCreditoAceptadasSunatJson(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/notas_credito_aceptadas_sunat/json.html";
    }

    @GetMapping("/guias-remision-sunat")
    public String guiasRemisionSunat() {
        return "forward:/frontend/pages/facturacion/guia_remision_sunat/index.html";
    }

    @GetMapping("/guias-remision-sunat/{id}/xml")
    public String guiasRemisionSunatXml(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/guia_remision_sunat/xml.html";
    }

    @GetMapping("/guias-remision-sunat/{id}/json")
    public String guiasRemisionSunatJson(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/guia_remision_sunat/json.html";
    }

    @GetMapping("/notas-debito/{id}/xml")
    public String notasDebitoXml(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/notas_debito/xml.html";
    }

    @GetMapping("/notas-debito/{id}/json")
    public String notasDebitoJson(@PathVariable Long id) {
        return "forward:/frontend/pages/facturacion/notas_debito/json.html";
    }

    @GetMapping("/borradores/editar")
    public String editarBorrador() {
        return "forward:/frontend/pages/facturacion/borradores/editar.html";
    }

    @GetMapping("/guia-remision")
    public String guiaRemision() {
        return "redirect:/guia-remision";
    }

    @GetMapping("/guia-remision/registro")
    public String registroGuiaRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/RegistroGuiaRemision.html";
    }

    @GetMapping("/cobranzas")
    public String cobranzas() {
        return "forward:/frontend/pages/facturacion/cobranzas/ListaCobranzas.html";
    }

    @GetMapping("/letras")
    public String letras() {
        return "forward:/frontend/pages/facturacion/letras/ListaLetras.html";
    }

    @GetMapping("/cuotasv3/deudas")
    public String gestionDeudas() {
        return "facturacion/cuotasv3/deudas";
    }

    @GetMapping("/cuotasv3/abonos-registrados")
    public String abonosRegistrados() {
        return "facturacion/cuotasv3/abonos_registrados";
    }

    @GetMapping("/inventariov3/inventario")
    public String inventarioV3() {
        return "facturacion/inventariov3/inventario";
    }

    @GetMapping("/inventario")
    public String inventarioAlias() {
        return "redirect:/facturacion/inventariov3/inventario";
    }

    @GetMapping("/notas-debito")
    public String notasDebito() {
        return "forward:/frontend/pages/facturacion/notas_debito/index.html";
    }

    @GetMapping("/notas-credito")
    public String notasCredito() {
        return "forward:/frontend/pages/facturacion/notas_credito/index.html";
    }

    @GetMapping("/notas-credito/comprobantes")
    public String notasCreditoComprobantes() {
        return "forward:/frontend/pages/facturacion/notas-credito/ListaComprobantes.html";
    }

    @GetMapping("/comprobantes/form")
    public String comprobanteForm() {
        return "forward:/frontend/pages/facturacion/comprobantes/factura_form.html";
    }

    @GetMapping("/notas-credito/form")
    public String notaCreditoForm() {
        return "forward:/frontend/pages/facturacion/notas-credito/nota_credito_form.html";
    }

    @GetMapping("/notas-credito/nueva")
    public String notaCreditoNueva() {
        return "forward:/frontend/pages/facturacion/notas_credito/nota_credito_form.html";
    }

    @GetMapping("/notas-debito/nueva")
    public String notaDebitoNueva() {
        return "forward:/frontend/pages/facturacion/notas_debito/nota_debito_form.html";
    }

    @GetMapping("/reportes")
    public String reportes() {
        return "forward:/frontend/pages/facturacion/reportes/ReportesConsolidados.html";
    }
}
