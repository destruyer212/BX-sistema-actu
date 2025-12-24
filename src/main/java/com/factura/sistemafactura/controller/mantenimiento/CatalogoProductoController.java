package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.almacen.productos.ProductoCatalogoResponse;
import com.factura.sistemafactura.service.catalogos.CatalogoProductoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalogo/productos")
public class CatalogoProductoController {

    private final CatalogoProductoService catalogoProductoService;

    public CatalogoProductoController(CatalogoProductoService catalogoProductoService) {
        this.catalogoProductoService = catalogoProductoService;
    }

    @GetMapping
    public ResponseEntity<List<ProductoCatalogoResponse>> buscar(@RequestParam(value = "query", required = false) String query) {
        return ResponseEntity.ok(catalogoProductoService.buscar(query));
    }
}
