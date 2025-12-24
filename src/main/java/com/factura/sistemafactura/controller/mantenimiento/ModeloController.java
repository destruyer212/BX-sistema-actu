package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.catalogos.ModeloRequest;
import com.factura.sistemafactura.dto.catalogos.ModeloResponse;
import com.factura.sistemafactura.service.catalogos.ModeloService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/modelos")
public class ModeloController {

    private final ModeloService modeloService;

    public ModeloController(ModeloService modeloService) {
        this.modeloService = modeloService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MODELO_VER')")
    public ResponseEntity<Page<ModeloResponse>> listar(@RequestParam(value = "nombre", required = false) String nombre,
                                                       @RequestParam(value = "estado", required = false) String estado,
                                                       @RequestParam(value = "marcaId", required = false) Long marcaId,
                                                       Pageable pageable) {
        return ResponseEntity.ok(modeloService.listar(nombre, estado, marcaId, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MODELO_GESTIONAR')")
    public ResponseEntity<ModeloResponse> crear(@Validated @RequestBody ModeloRequest request) {
        return ResponseEntity.ok(modeloService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MODELO_GESTIONAR')")
    public ResponseEntity<ModeloResponse> actualizar(@PathVariable Long id,
                                                     @Validated @RequestBody ModeloRequest request) {
        return ResponseEntity.ok(modeloService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('MODELO_GESTIONAR')")
    public ResponseEntity<ModeloResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(modeloService.toggleEstado(id));
    }
}
