package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarItemRequest;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizConfirmarResponse;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizItemRequest;
import com.factura.sistemafactura.dto.inventario.matriz.InventarioMatrizResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardarResponse;
import com.factura.sistemafactura.service.almacen.InventarioV3Service;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventariov3")
public class InventarioV3MatrizController {

    private final InventarioV3Service inventarioV3Service;

    public InventarioV3MatrizController(InventarioV3Service inventarioV3Service) {
        this.inventarioV3Service = inventarioV3Service;
    }

    @GetMapping("/stock-matriz")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<InventarioMatrizResponse> listarMatriz(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(inventarioV3Service.listarMatrizStock(search));
    }

    @PostMapping("/pendientes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<InventarioPendienteGuardarResponse> guardarPendientes(
            @RequestBody List<InventarioMatrizItemRequest> items) {
        return ResponseEntity.ok(inventarioV3Service.guardarPendientesMatriz(items));
    }

    @PostMapping("/confirmar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<InventarioMatrizConfirmarResponse> confirmarInventario(
            @RequestParam(defaultValue = "false") boolean dryRun,
            @RequestBody(required = false) List<InventarioMatrizConfirmarItemRequest> items) {
        return ResponseEntity.ok(inventarioV3Service.confirmarInventarioMatriz(items, dryRun));
    }
}
