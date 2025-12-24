package com.factura.sistemafactura.controller.personas;

import com.factura.sistemafactura.dto.personas.proveedores.ProveedorCatalogosResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorExportResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorRequest;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorResponse;
import com.factura.sistemafactura.service.personas.ProveedorService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PROVEEDOR_VER')")
    public ResponseEntity<List<ProveedorResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                          @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(proveedorService.listar(termino, estado));
    }

    @GetMapping("/export/denormalizado")
    @PreAuthorize("hasAuthority('PROVEEDOR_VER')")
    public ResponseEntity<List<ProveedorExportResponse>> exportarDenormalizado() {
        return ResponseEntity.ok(proveedorService.exportar());
    }

    @GetMapping("/catalogos")
    @PreAuthorize("hasAuthority('PROVEEDOR_VER')")
    public ResponseEntity<ProveedorCatalogosResponse> catalogos() {
        return ResponseEntity.ok(proveedorService.obtenerCatalogos());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PROVEEDOR_CREAR')")
    public ResponseEntity<ProveedorResponse> crear(@Validated @RequestBody ProveedorRequest request) {
        return ResponseEntity.ok(proveedorService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PROVEEDOR_EDITAR')")
    public ResponseEntity<ProveedorResponse> actualizar(@PathVariable Long id,
                                                        @Validated @RequestBody ProveedorRequest request) {
        return ResponseEntity.ok(proveedorService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('PROVEEDOR_INACTIVAR')")
    public ResponseEntity<ProveedorResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(proveedorService.toggleEstado(id));
    }
}
