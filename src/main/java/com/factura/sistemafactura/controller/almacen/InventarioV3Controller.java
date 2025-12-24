package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionRequest;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionResponse;
import com.factura.sistemafactura.dto.inventario.aprobacion.InventarioAprobacionResultado;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteGuardarResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteMovimientoResponse;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteRequest;
import com.factura.sistemafactura.dto.inventario.pendientes.InventarioPendienteViewResponse;
import com.factura.sistemafactura.service.almacen.InventarioV3Service;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventario")
public class InventarioV3Controller {

    private final InventarioV3Service inventarioV3Service;

    public InventarioV3Controller(InventarioV3Service inventarioV3Service) {
        this.inventarioV3Service = inventarioV3Service;
    }

    @GetMapping("/pendiente")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<InventarioPendienteViewResponse> listarPendiente(
            @RequestParam(required = false) Long almacenId) {
        return ResponseEntity.ok(inventarioV3Service.listarPendiente(almacenId));
    }

    @PostMapping("/pendiente")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<InventarioPendienteGuardarResponse> guardarPendiente(
            @Validated @RequestBody InventarioPendienteRequest request) {
        return ResponseEntity.ok(inventarioV3Service.guardarPendiente(request));
    }

    @PostMapping("/aprobar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<?> aprobarPendientes(@RequestBody(required = false) InventarioAprobacionRequest request) {
        LocalDate fecha = request != null ? request.getFecha() : null;
        InventarioAprobacionResultado resultado = inventarioV3Service.aprobarPendientes(fecha);
        if (resultado.getRechazados() != null && !resultado.getRechazados().isEmpty()) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", "Inventario fuera de ventana");
            body.put("rechazados", resultado.getRechazados());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
        }
        InventarioAprobacionResponse response = new InventarioAprobacionResponse();
        response.setAprobados(resultado.getAprobados());
        response.setTotalAprobados(resultado.getAprobados() != null ? resultado.getAprobados().size() : 0);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<InventarioPendienteMovimientoResponse>> listarPendientes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(inventarioV3Service.listarPendientes(desde, hasta));
    }
}
