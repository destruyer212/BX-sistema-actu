package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.InventarioConfirmarRequest;
import com.factura.sistemafactura.dto.InventarioJobProgresoResponse;
import com.factura.sistemafactura.dto.InventarioJobResponse;
import com.factura.sistemafactura.dto.InventarioPendientesResponse;
import com.factura.sistemafactura.service.InventarioPendienteJobService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventarios")
public class InventariosPendientesController {

    private final InventarioPendienteJobService inventarioPendienteJobService;

    public InventariosPendientesController(InventarioPendienteJobService inventarioPendienteJobService) {
        this.inventarioPendienteJobService = inventarioPendienteJobService;
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<InventarioPendientesResponse> listarPendientes(
            @RequestParam(required = false) Integer dias) {
        return ResponseEntity.ok(inventarioPendienteJobService.listarPendientes(dias));
    }

    @PostMapping("/confirmar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<InventarioJobResponse> confirmar(@RequestBody(required = false) InventarioConfirmarRequest request) {
        return ResponseEntity.ok(inventarioPendienteJobService.iniciarConfirmacion(request));
    }

    @GetMapping("/confirmar/{jobId}/progreso")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<InventarioJobProgresoResponse> progreso(@PathVariable Long jobId) {
        return ResponseEntity.ok(inventarioPendienteJobService.obtenerProgreso(jobId));
    }
}
