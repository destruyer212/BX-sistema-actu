package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoDisponibilidadResponse;
import com.factura.sistemafactura.service.facturacion.NotaCreditoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;

@RestController
@RequestMapping("/api/notas-credito")
public class NotaCreditoController {

    private final NotaCreditoService notaCreditoService;
    private final ComprobanteVentaService comprobanteVentaService;

    public NotaCreditoController(NotaCreditoService notaCreditoService,
            ComprobanteVentaService comprobanteVentaService) {
        this.notaCreditoService = notaCreditoService;
        this.comprobanteVentaService = comprobanteVentaService;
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
        return ResponseEntity.ok(notaCreditoService.listar(texto, cliente, fechaInicio, fechaFin,
                sunatEstado, motivoCodigo, estadoEnvio));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(notaCreditoService.obtener(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/preload")
    public ResponseEntity<?> preload(@RequestParam("comprobanteId") Long comprobanteId) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.obtenerNotaCreditoPrefill(comprobanteId));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<?> disponibilidad(@RequestParam("comprobanteId") Long comprobanteId) {
        try {
            List<NotaCreditoDisponibilidadResponse> resp = notaCreditoService.obtenerDisponibilidad(comprobanteId);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/borrador")
    public ResponseEntity<?> guardarBorrador(@RequestBody NotaRequest request) {
        try {
            NotaResponse resp = notaCreditoService.guardarBorrador(request);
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
            NotaResponse resp = notaCreditoService.emitir(request);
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
            NotaResponse resp = notaCreditoService.emitirPorId(id);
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
            NotaResponse resp = notaCreditoService.enviarSunat(id);
            if (resp.getSunatWarning() != null && !resp.getSunatWarning().isBlank()) {
                return ResponseEntity.ok()
                        .header("X-Sunat-Warning", resp.getSunatWarning())
                        .body(resp);
            }
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(buildError("SUNAT_CONFLICT", ex.getMessage(), ex));
        } catch (ResponseStatusException ex) {
            HttpStatus status = ex.getStatus();
            String message = ex.getReason() != null ? ex.getReason() : ex.getMessage();
            if (status == HttpStatus.CONFLICT) {
                return ResponseEntity.status(status)
                        .body(buildError("SUNAT_CONFLICT", message, ex));
            }
            return ResponseEntity.status(status).body(Map.of("message", message));
        }
    }

    private Map<String, String> buildError(String errorCode, String message, Throwable ex) {
        String detail = resolveRootMessage(ex);
        return Map.of(
                "errorCode", resolveErrorCode(errorCode, message, detail),
                "message", safeMessage(message),
                "detail", safeMessage(detail));
    }

    private String resolveRootMessage(Throwable ex) {
        if (ex == null) {
            return null;
        }
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : ex.getMessage();
    }

    private String resolveErrorCode(String fallback, String message, String detail) {
        String value = (detail != null ? detail : message);
        if (value == null) {
            return fallback;
        }
        String lower = value.toLowerCase();
        if (lower.contains("datos incompletos para sunat")) {
            return "SUNAT_CONFIG_MISSING";
        }
        if (lower.contains("certificado") || lower.contains("pfx")) {
            return "SUNAT_CERT_ERROR";
        }
        if (lower.contains("soapfault")) {
            return "SUNAT_SOAP_FAULT";
        }
        if (lower.contains("timeout")) {
            return "SUNAT_TIMEOUT";
        }
        return fallback;
    }

    private String safeMessage(String message) {
        if (message == null) {
            return null;
        }
        return message.replaceAll("(?i)password\\s*[:=]\\s*[^\\s]+", "password=***");
    }
}
