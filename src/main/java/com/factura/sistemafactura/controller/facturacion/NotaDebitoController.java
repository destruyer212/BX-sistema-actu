package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.service.facturacion.NotaDebitoService;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notas-debito")
public class NotaDebitoController {

    private final NotaDebitoService notaDebitoService;

    public NotaDebitoController(NotaDebitoService notaDebitoService) {
        this.notaDebitoService = notaDebitoService;
    }

    @GetMapping
    public ResponseEntity<List<NotaListResponse>> listar(
            @RequestParam(value = "texto", required = false) String texto,
            @RequestParam(value = "cliente", required = false) String cliente,
            @RequestParam(value = "fechaInicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "sunatEstado", required = false) String sunatEstado,
            @RequestParam(value = "motivoCodigo", required = false) String motivoCodigo,
            @RequestParam(value = "estadoEnvio", required = false) String estadoEnvio) {
        return ResponseEntity.ok(notaDebitoService.listar(texto, cliente, fechaInicio, fechaFin,
                sunatEstado, motivoCodigo, estadoEnvio));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(notaDebitoService.obtener(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/borrador")
    public ResponseEntity<?> guardarBorrador(@RequestBody NotaRequest request) {
        try {
            NotaResponse resp = notaDebitoService.guardarBorrador(request);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/emitir")
    public ResponseEntity<?> emitir(@RequestBody NotaRequest request) {
        try {
            NotaResponse resp = notaDebitoService.emitir(request);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/emitir")
    public ResponseEntity<?> emitirPorId(@PathVariable Long id) {
        try {
            NotaResponse resp = notaDebitoService.emitirPorId(id);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/enviar-sunat")
    public ResponseEntity<?> enviarSunat(@PathVariable Long id) {
        try {
            NotaResponse resp = notaDebitoService.enviarSunat(id);
            if (resp.getSunatWarning() != null && !resp.getSunatWarning().isBlank()) {
                return ResponseEntity.ok()
                        .header("X-Sunat-Warning", resp.getSunatWarning())
                        .body(resp);
            }
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }
}
