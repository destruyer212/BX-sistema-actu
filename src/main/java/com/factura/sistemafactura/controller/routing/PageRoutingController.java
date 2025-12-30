package com.factura.sistemafactura.controller.routing;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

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

    @GetMapping("/mantenimiento/productos/importar")
    public String importarProductos() {
        return "forward:/frontend/pages/mantenimiento/productos/ImportarProductos.html";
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

    @GetMapping("/personas/conductores")
    public String conductoresAlias() {
        return "redirect:/conductores";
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
        return "redirect:/facturacion/comprobantes";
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

    @GetMapping("/almacen/compras")
    public String gestionCompras() {
        return "forward:/frontend/pages/almacen/compras/GestionCompras.html";
    }

    @GetMapping("/almacen/compras/productos/{productoId}/historial")
    public String historialProductoCompras(@PathVariable Long productoId) {
        return "forward:/frontend/pages/almacen/compras/HistorialProducto.html";
    }

    @GetMapping("/almacen/inventario")
    public String inventarioAlmacenAlias() {
        return "redirect:/facturacion/inventariov3/inventario";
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
        return "redirect:/guia-remision";
    }
}
