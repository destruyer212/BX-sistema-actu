package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ProveedorCatalogosResponse;
import com.factura.sistemafactura.dto.ProveedorExportResponse;
import com.factura.sistemafactura.dto.ProveedorRequest;
import com.factura.sistemafactura.dto.ProveedorResponse;
import com.factura.sistemafactura.service.ProveedorService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@PreAuthorize("hasAuthority('Administrador')")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public ResponseEntity<List<ProveedorResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                          @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(proveedorService.listar(termino, estado));
    }

    @GetMapping("/export/denormalizado")
    public ResponseEntity<List<ProveedorExportResponse>> exportarDenormalizado() {
        return ResponseEntity.ok(proveedorService.exportar());
    }

    @GetMapping("/catalogos")
    public ResponseEntity<ProveedorCatalogosResponse> catalogos() {
        return ResponseEntity.ok(proveedorService.obtenerCatalogos());
    }

    @PostMapping
    public ResponseEntity<ProveedorResponse> crear(@Validated @RequestBody ProveedorRequest request) {
        return ResponseEntity.ok(proveedorService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProveedorResponse> actualizar(@PathVariable Long id,
                                                        @Validated @RequestBody ProveedorRequest request) {
        return ResponseEntity.ok(proveedorService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    public ResponseEntity<ProveedorResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(proveedorService.toggleEstado(id));
    }
}
