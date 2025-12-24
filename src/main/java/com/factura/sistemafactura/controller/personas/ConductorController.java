package com.factura.sistemafactura.controller.personas;

import com.factura.sistemafactura.dto.personas.conductores.ConductorRequest;
import com.factura.sistemafactura.dto.personas.conductores.ConductorResponse;
import com.factura.sistemafactura.service.personas.ConductorService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conductores")
public class ConductorController {

    private final ConductorService conductorService;

    public ConductorController(ConductorService conductorService) {
        this.conductorService = conductorService;
    }

    @GetMapping
    public ResponseEntity<List<ConductorResponse>> listar(@RequestParam(value = "activos", required = false) Boolean activos) {
        if (Boolean.TRUE.equals(activos)) {
            return ResponseEntity.ok(conductorService.listarActivos());
        }
        return ResponseEntity.ok(conductorService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConductorResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(conductorService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<ConductorResponse> crear(@Validated @RequestBody ConductorRequest request) {
        return ResponseEntity.ok(conductorService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConductorResponse> actualizar(@PathVariable Long id,
                                                       @Validated @RequestBody ConductorRequest request) {
        return ResponseEntity.ok(conductorService.actualizar(id, request));
    }

    @PostMapping("/{id}/inactivar")
    public ResponseEntity<ConductorResponse> inactivar(@PathVariable Long id) {
        return ResponseEntity.ok(conductorService.inactivar(id));
    }

    @PostMapping("/{id}/activar")
    public ResponseEntity<ConductorResponse> activar(@PathVariable Long id) {
        return ResponseEntity.ok(conductorService.activar(id));
    }
}
