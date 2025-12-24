package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.inventario.pendientes.InventarioProductoResponse;
import com.factura.sistemafactura.service.almacen.InventarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
@PreAuthorize("hasAuthority('BAJO_STOCK_VER')")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping("/productos")
    public ResponseEntity<List<InventarioProductoResponse>> listar() {
        return ResponseEntity.ok(inventarioService.listarInventario());
    }
}
