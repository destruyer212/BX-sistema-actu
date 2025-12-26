package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarRequest;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioConfirmarResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendientesResponse;
import com.factura.sistemafactura.service.almacen.InventarioPendienteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventarios")
public class InventariosPendientesController {

    private final InventarioPendienteService inventarioPendienteService;

    public InventariosPendientesController(InventarioPendienteService inventarioPendienteService) {
        this.inventarioPendienteService = inventarioPendienteService;
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<InventarioPendientesResponse> listarPendientes(
            @RequestParam(required = false) Integer dias) {
        return ResponseEntity.ok(inventarioPendienteService.listarPendientes(dias));
    }

    @PostMapping("/confirmar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<InventarioConfirmarResponse> confirmar(@RequestBody(required = false) InventarioConfirmarRequest request) {
        return ResponseEntity.ok(inventarioPendienteService.confirmarPendientesInventario(request));
    }
}
