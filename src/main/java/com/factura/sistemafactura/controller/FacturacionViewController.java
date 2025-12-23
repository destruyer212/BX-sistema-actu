package com.factura.sistemafactura.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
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
        return "forward:/frontend/pages/facturacion/pedidos/NotasDePedido.html";
    }

    @GetMapping("/comprobantes")
    public String comprobantes() {
        return "forward:/frontend/pages/facturacion/comprobantes/FacturasBoletas.html";
    }

    @GetMapping("/guias-remision")
    public String guiasRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/guias_remision_listado.html";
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
        return "forward:/frontend/pages/facturacion/pedidos/NotasDePedido.html";
    }

    @GetMapping("/pedidos/v2")
    public String pedidosV2() {
        return "forward:/frontend/pages/nota_pedido_v2.html";
    }

    @GetMapping("/borradores")
    public String borradores() {
        return "forward:/frontend/pages/facturacion/borradores/index.html";
    }

    @GetMapping("/borradores/editar")
    public String editarBorrador() {
        return "forward:/frontend/pages/facturacion/borradores/editar.html";
    }

    @GetMapping("/guia-remision")
    public String guiaRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/guias_remision_listado.html";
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

    @GetMapping("/inventariov3/inventario")
    public String inventarioV3() {
        return "facturacion/inventariov3/inventario";
    }

    @GetMapping("/notas-debito")
    public String notasDebito() {
        return "forward:/frontend/pages/facturacion/notas-debito/ListaNotasDebito.html";
    }

    @GetMapping("/notas-credito")
    public String notasCredito() {
        return "forward:/frontend/pages/facturacion/notas-credito/NotasCredito.html";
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

    @GetMapping("/reportes")
    public String reportes() {
        return "forward:/frontend/pages/facturacion/reportes/ReportesConsolidados.html";
    }
}
