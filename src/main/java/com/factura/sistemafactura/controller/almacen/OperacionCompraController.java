package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraDetalleResponse;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraRegularizarRequest;
import com.factura.sistemafactura.dto.almacen.compra.OperacionCompraResumenResponse;
import com.factura.sistemafactura.service.almacen.OperacionCompraService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/compras/operaciones")
public class OperacionCompraController {

    private final OperacionCompraService operacionCompraService;

    public OperacionCompraController(OperacionCompraService operacionCompraService) {
        this.operacionCompraService = operacionCompraService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<OperacionCompraResumenResponse>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String origen) {
        return ResponseEntity.ok(operacionCompraService.listarOperaciones(fechaInicio, fechaFin, estado, origen));
    }

    @GetMapping("/{operacionId}")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<OperacionCompraDetalleResponse> detalle(@PathVariable Long operacionId) {
        return ResponseEntity.ok(operacionCompraService.obtenerDetalle(operacionId));
    }

    @PostMapping("/{operacionId}/regularizar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<OperacionCompraDetalleResponse> regularizar(
            @PathVariable Long operacionId,
            @RequestBody OperacionCompraRegularizarRequest request) {
        return ResponseEntity.ok(operacionCompraService.regularizarOperacion(operacionId, request));
    }

    @GetMapping("/{operacionId}/comprobantes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<String>> comprobantes(@PathVariable Long operacionId) {
        List<String> comprobantes = operacionCompraService.obtenerComprobantesOperacion(operacionId);
        if (comprobantes.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(comprobantes);
    }
}
