package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoEmitirRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoFacturarRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.NotaPedidoListadoResponse;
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
                                            @RequestParam(required = false) Integer size) {
        long start = System.nanoTime();
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 50 : size;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(
                safePage, safeSize,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaCreacion", "id"));
        org.springframework.data.domain.Page<NotaPedidoListadoResponse> resp = notaPedidoService.listar(pageable);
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

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<NotaPedidoResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(notaPedidoService.cancelar(id));
    }

    @PostMapping("/{id}/emitir-comprobante")
    public ResponseEntity<?> emitirComprobante(@PathVariable Long id,
            @Validated @RequestBody NotaPedidoEmitirRequest request) {
        try {
            log.info("[NotaPedido] emitir comprobante request notaId={} tipo={}", id, request != null ? request.getTipo() : null);
            ComprobanteVentaResponse resp = notaPedidoService.emitirComprobanteDesdeNota(id, request.getTipo());
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", ex.getMessage(),
                    "code", "VALIDACION"
            ));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of(
                    "message", ex.getMessage(),
                    "code", "ESTADO_INVALIDO"
            ));
        } catch (ConflictException ex) {
            return ResponseEntity.status(409).body(Map.of(
                    "message", ex.getMessage(),
                    "code", "CONFLICTO"
            ));
        }
    }

    @PutMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmar(@PathVariable Long id) {
        return aprobar(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<NotaPedidoResponse> eliminar(@PathVariable Long id) {
        return cancelar(id);
    }
}
