package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ProductoRequest;
import com.factura.sistemafactura.dto.ProductoResponse;
import com.factura.sistemafactura.service.ProductoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/productos")
@PreAuthorize("hasAuthority('Administrador')")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public ResponseEntity<Page<ProductoResponse>> listar(Pageable pageable) {
        return ResponseEntity.ok(productoService.listar(pageable));
    }

    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Validated @RequestBody ProductoRequest request) {
        return ResponseEntity.ok(productoService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizar(@PathVariable Long id,
                                                       @Validated @RequestBody ProductoRequest request) {
        return ResponseEntity.ok(productoService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    public ResponseEntity<ProductoResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.toggleEstado(id));
    }
}
