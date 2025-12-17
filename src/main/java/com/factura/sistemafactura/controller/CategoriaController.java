package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.CategoriaRequest;
import com.factura.sistemafactura.dto.CategoriaResponse;
import com.factura.sistemafactura.service.CategoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categorias")
@PreAuthorize("hasAuthority('Administrador')")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public ResponseEntity<Page<CategoriaResponse>> listar(@RequestParam(value = "nombre", required = false) String nombre,
                                                          @RequestParam(value = "estado", required = false) String estado,
                                                          Pageable pageable) {
        return ResponseEntity.ok(categoriaService.listar(nombre, estado, pageable));
    }

    @PostMapping
    public ResponseEntity<CategoriaResponse> crear(@Validated @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(categoriaService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponse> actualizar(@PathVariable Long id,
                                                        @Validated @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(categoriaService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    public ResponseEntity<CategoriaResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaService.toggleEstado(id));
    }
}
