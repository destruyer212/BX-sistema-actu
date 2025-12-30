package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoFacturarRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoListadoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoMotivoRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoVentaConfirmadaResponse;
import com.factura.sistemafactura.service.facturacion.NotaPedidoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/notas-pedido", "/api/nota-pedido"})
public class NotaPedidoController {

    private final NotaPedidoService notaPedidoService;
    private static final Logger log = LoggerFactory.getLogger(NotaPedidoController.class);

    public NotaPedidoController(NotaPedidoService notaPedidoService) {
        this.notaPedidoService = notaPedidoService;
    }

    @GetMapping("/next-number")
    @Deprecated
    public ResponseEntity<Map<String, Object>> siguienteNumero() {
        // Endpoint legacy, UI ya no lo usa. No consulta series ni consume correlativo.
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("serie", null);
        body.put("correlativo", null);
        body.put("numero", null);
        body.put("mensaje", "Pendiente");
        return ResponseEntity.ok(body);
    }

    @PostMapping
    public ResponseEntity<?> crear(@Validated @RequestBody NotaPedidoRequest request) {
        try {
            return ResponseEntity.ok(notaPedidoService.crear(request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", ex.getMessage(),
                    "fieldErrors", java.util.List.of()
            ));
        }
    }

    @GetMapping
    public ResponseEntity<List<NotaPedidoListadoResponse>> listar() {
        long start = System.nanoTime();
        List<NotaPedidoListadoResponse> resp = notaPedidoService.listar();
        long totalMs = (System.nanoTime() - start) / 1_000_000;
        log.info("[NP_PERF] total_ms={} rowsReturned={}", totalMs, resp.size());
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/page")
    public ResponseEntity<?> listarPaginado(@RequestParam(required = false) Integer page,
                                            @RequestParam(required = false) Integer size,
                                            @RequestParam(required = false) String texto,
                                            @RequestParam(required = false) String estado,
                                            @RequestParam(required = false) Long clienteId,
                                            @RequestParam(required = false) String clienteDocumento,
                                            @RequestParam(required = false)
                                            @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                                            java.time.LocalDate fechaInicio,
                                            @RequestParam(required = false)
                                            @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                                            java.time.LocalDate fechaFin) {
        long start = System.nanoTime();
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : size;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(
                safePage, safeSize,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaCreacion", "id"));
        java.util.List<String> estados = null;
        if (estado != null && !estado.isBlank()) {
            estados = java.util.Arrays.stream(estado.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(java.util.stream.Collectors.toList());
        }
        org.springframework.data.domain.Page<NotaPedidoListadoResponse> resp =
                notaPedidoService.listar(pageable, texto, estados, clienteId, clienteDocumento, fechaInicio, fechaFin);
        long totalMs = (System.nanoTime() - start) / 1_000_000;
        log.info("[NP_PERF] total_ms={} rowsReturned={}", totalMs, resp.getNumberOfElements());
        log.info("[NP_PERF] paged=true page={} size={}", safePage, safeSize);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotaPedidoResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(notaPedidoService.obtener(id));
    }

    @PostMapping("/{id}/facturar/borrador")
    public ResponseEntity<?> guardarBorrador(@PathVariable Long id, @Validated @RequestBody NotaPedidoFacturarRequest request) {
        try {
            return ResponseEntity.ok(notaPedidoService.guardarBorrador(id, request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/aprobar")
    public ResponseEntity<?> aprobar(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(notaPedidoService.aprobar(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/confirmar-venta")
    public ResponseEntity<?> confirmarVenta(@PathVariable Long id, @RequestBody(required = false) NotaPedidoMotivoRequest request) {
        try {
            String motivo = request != null ? request.getMotivo() : null;
            NotaPedidoVentaConfirmadaResponse resp = notaPedidoService.confirmarVenta(id, motivo);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(@PathVariable Long id, @RequestBody(required = false) NotaPedidoMotivoRequest request) {
        try {
            String motivo = request != null ? request.getMotivo() : null;
            return ResponseEntity.ok(notaPedidoService.cancelar(id, motivo));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelarPut(@PathVariable Long id, @RequestBody(required = false) NotaPedidoMotivoRequest request) {
        return cancelar(id, request);
    }

    @PostMapping("/{id}/emitir-comprobante")
    public ResponseEntity<?> emitirComprobante(@PathVariable Long id) {
        log.info("[NotaPedido] emitir comprobante bloqueado notaId={}", id);
        return ResponseEntity.status(409).body(Map.of(
                "message", "No se permite emitir comprobantes desde Nota de Pedido.",
                "code", "BLOQUEADO"
        ));
    }

    @PutMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmar(@PathVariable Long id) {
        return aprobar(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        return cancelar(id, null);
    }
}
