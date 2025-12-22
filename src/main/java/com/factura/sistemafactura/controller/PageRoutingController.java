package com.factura.sistemafactura.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador sencillo para enrutar a vistas estáticas (Thymeleaf/HTML) desde
 * rutas legibles.
 */
@Controller
public class PageRoutingController {

    @GetMapping("/login")
    public String loginPage() {
        // Redirige al login estático
        return "forward:/frontend/auth/login.html";
    }

    @GetMapping("/mantenimiento/usuarios")
    public String usuariosPage() {
        // Redirige al listado de gestión de usuarios
        return "forward:/frontend/pages/mantenimiento/usuarios/GestionUsuarios.html";
    }

    @GetMapping("/mantenimiento/parametros")
    public String parametros() {
        return "forward:/frontend/pages/mantenimiento/parametros/ListaParametros.html";
    }

    @GetMapping("/mantenimiento/categorias")
    public String categorias() {
        return "forward:/frontend/pages/mantenimiento/categorias/ListaCategorias.html";
    }

    @GetMapping("/mantenimiento/almacenes")
    public String almacenes() {
        return "forward:/frontend/pages/mantenimiento/almacenes/GestionAlmacenes.html";
    }

    @GetMapping("/mantenimiento/marcas")
    public String marcas() {
        return "forward:/frontend/pages/mantenimiento/marcas/ListaMarcas.html";
    }

    @GetMapping("/mantenimiento/modelos")
    public String modelos() {
        return "forward:/frontend/pages/mantenimiento/modelos/ListaModelos.html";
    }

    @GetMapping("/personas/funcionarios")
    public String funcionarios() {
        return "forward:/frontend/pages/personas/funcionarios/funcionarios.html";
    }

    @GetMapping("/personas/clientes")
    public String clientes() {
        return "forward:/frontend/pages/personas/clientes/clientes.html";
    }

    @GetMapping("/personas/proveedores")
    public String proveedores() {
        return "forward:/frontend/pages/personas/proveedores/GestionProveedores.html";
    }

    @GetMapping("/conductores")
    public String conductores() {
        return "forward:/frontend/pages/conductores/index.html";
    }

    @GetMapping("/almacen/productos")
    public String productos() {
        return "forward:/frontend/pages/almacen/productos/ListaProductos.html";
    }

    @GetMapping("/almacen/movimientos")
    public String movimientos() {
        return "forward:/frontend/pages/almacen/movimientos/ListaMovimientos.html";
    }

    @GetMapping("/almacen/comprobantes")
    public String comprobantesAlmacen() {
        return "forward:/frontend/pages/almacen/comprobantes/Comprobantes.html";
    }

    @GetMapping("/almacen/kardex")
    public String kardex() {
        return "forward:/frontend/pages/almacen/kardex/KardexProductos.html";
    }

    @GetMapping("/nota-pedido")
    public String notaPedidoListado() {
        return "forward:/frontend/pages/nota_pedido/index.html";
    }

    @GetMapping("/nota-pedido/nuevo")
    public String notaPedidoNuevo() {
        return "forward:/frontend/pages/nota_pedido/nuevo.html";
    }

    @GetMapping("/almacen/bajo-stock")
    public String bajoStock() {
        return "forward:/frontend/pages/almacen/bajo-stock/BajoStock.html";
    }

    @GetMapping("/facturacion/pedidos")
    public String pedidos() {
        return "forward:/frontend/pages/facturacion/pedidos/NotasDePedido.html";
    }

    @GetMapping("/facturacion/pedidos/v2")
    public String pedidosV2() {
        return "forward:/frontend/pages/nota_pedido_v2.html";
    }

    @GetMapping("/facturacion/comprobantes")
    public String comprobantes() {
        return "forward:/frontend/pages/facturacion/comprobantes/FacturasBoletas.html";
    }

    @GetMapping("/facturacion/borradores")
    public String borradores() {
        return "forward:/frontend/pages/facturacion/borradores/index.html";
    }

    @GetMapping("/facturacion/borradores/editar")
    public String editarBorrador() {
        return "forward:/frontend/pages/facturacion/borradores/editar.html";
    }

    @GetMapping("/facturacion/guia-remision")
    public String guiaRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/guias_remision_listado.html";
    }

    @GetMapping("/facturacion/guia-remision/registro")
    public String registroGuiaRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/RegistroGuiaRemision.html";
    }

    @GetMapping("/guia-remision/nueva")
    public String nuevaGuiaRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/guia_remision_nueva.html";
    }

    @GetMapping("/guia-remision")
    public String listadoGuiasRemision() {
        return "forward:/frontend/pages/facturacion/guia-remision/guias_remision_listado.html";
    }

    @GetMapping("/guias-remision")
    public String listadoGuiasRemisionAlias() {
        return "forward:/frontend/pages/facturacion/guia-remision/guias_remision_listado.html";
    }

    @GetMapping("/facturacion/cobranzas")
    public String cobranzas() {
        return "forward:/frontend/pages/facturacion/cobranzas/ListaCobranzas.html";
    }

    @GetMapping("/facturacion/letras")
    public String letras() {
        return "forward:/frontend/pages/facturacion/letras/ListaLetras.html";
    }

    @GetMapping("/facturacion/notas-debito")
    public String notasDebito() {
        return "forward:/frontend/pages/facturacion/notas-debito/ListaNotasDebito.html";
    }

    @GetMapping("/facturacion/notas-credito")
    public String notasCredito() {
        return "forward:/frontend/pages/facturacion/notas-credito/NotasCredito.html";
    }

    @GetMapping("/facturacion/notas-credito/comprobantes")
    public String notasCreditoComprobantes() {
        return "forward:/frontend/pages/facturacion/notas-credito/ListaComprobantes.html";
    }

    @GetMapping("/facturacion/comprobantes/form")
    public String comprobanteForm() {
        return "forward:/frontend/pages/facturacion/comprobantes/factura_form.html";
    }

    @GetMapping("/facturacion/notas-credito/form")
    public String notaCreditoForm() {
        return "forward:/frontend/pages/facturacion/notas-credito/nota_credito_form.html";
    }

    @GetMapping("/facturacion/reportes")
    public String reportes() {
        return "forward:/frontend/pages/facturacion/reportes/ReportesConsolidados.html";
    }
}
