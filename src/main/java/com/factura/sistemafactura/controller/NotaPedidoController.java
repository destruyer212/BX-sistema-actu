package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.NotaPedidoRequest;
import com.factura.sistemafactura.dto.NotaPedidoResponse;
import com.factura.sistemafactura.dto.NotaPedidoEmitirRequest;
import com.factura.sistemafactura.dto.ComprobanteVentaResponse;
import com.factura.sistemafactura.exception.ConflictException;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.dto.NotaPedidoFacturarRequest;
import com.factura.sistemafactura.dto.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.NotaPedidoListadoResponse;
import com.factura.sistemafactura.service.NotaPedidoService;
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
        return ResponseEntity.ok(notaPedidoService.listar());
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
