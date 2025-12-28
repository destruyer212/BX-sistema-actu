package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaBajaRequest;
import com.factura.sistemafactura.dto.sunat.ComprobanteBajaSunatResponse;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatBajaException;
import com.factura.sistemafactura.service.sunat.SunatEvidenceBajaException;
import com.factura.sistemafactura.service.sunat.SunatEvidencePayload;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/sunat")
public class ComprobanteBajaSunatController {

    private static final MediaType TEXT_PLAIN_UTF8 = MediaType.parseMediaType("text/plain; charset=UTF-8");
    private static final MediaType JSON_UTF8 = MediaType.parseMediaType("application/json; charset=UTF-8");

    private final ComprobanteBajaSunatService comprobanteBajaSunatService;
    private final ObjectMapper jsonMapper;
    private final XmlMapper xmlMapper;

    public ComprobanteBajaSunatController(ComprobanteBajaSunatService comprobanteBajaSunatService,
            ObjectMapper objectMapper) {
        this.comprobanteBajaSunatService = comprobanteBajaSunatService;
        this.jsonMapper = objectMapper;
        this.xmlMapper = new XmlMapper();
    }

    @PostMapping("/comprobantes/{id}/baja")
    public ResponseEntity<?> enviarBaja(@PathVariable Long id,
            @RequestBody(required = false) ComprobanteVentaBajaRequest request) {
        try {
            String motivo = request != null ? request.getMotivo() : null;
            String codigo = request != null ? request.getCodigo() : null;
            ComprobanteBajaSunatResponse resp = comprobanteBajaSunatService.enviarBaja(id, motivo, codigo);
            return ResponseEntity.ok(resp);
        } catch (SunatBajaException ex) {
            return ResponseEntity.status(500).body(Map.of(
                    "message", "Error enviando baja a SUNAT",
                    "traceId", safeText(ex.getTraceId()),
                    "detalle", safeText(ex.getDetalle()),
                    "paso", safeText(ex.getPaso())
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of(
                    "message", "Error enviando baja a SUNAT",
                    "detalle", safeText(ex.getMessage())
            ));
        }
    }

    @PostMapping("/baja/{comprobanteId}/consultar")
    public ResponseEntity<?> consultarBaja(@PathVariable Long comprobanteId) {
        try {
            ComprobanteBajaSunatResponse resp = comprobanteBajaSunatService.consultarBaja(comprobanteId);
            return ResponseEntity.ok(resp);
        } catch (SunatEvidenceBajaException ex) {
            return ResponseEntity.ok()
                    .header("X-Sunat-Warning", safeText(ex.getWarning()))
                    .body(ex.getResponse());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error consultando baja SUNAT"));
        }
    }

    @GetMapping("/baja/{comprobanteId}/cdr")
    public ResponseEntity<?> descargarCdrBaja(@PathVariable Long comprobanteId) {
        try {
            String traceId = UUID.randomUUID().toString();
            SunatEvidencePayload payload = comprobanteBajaSunatService.obtenerCdrBaja(comprobanteId, traceId);
            if (payload == null || payload.getData() == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró CDR de baja"));
            }
            String filename = filenameFromKey(payload.getKey(), "cdr-baja.zip");
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(payload.getData());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error descargando CDR de baja"));
        }
    }

    @GetMapping("/baja/{comprobanteId}/xml")
    public ResponseEntity<?> descargarXmlBaja(@PathVariable Long comprobanteId) {
        try {
            String traceId = UUID.randomUUID().toString();
            SunatEvidencePayload payload = comprobanteBajaSunatService.obtenerXmlBaja(comprobanteId, traceId);
            if (payload == null || payload.getData() == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró XML de baja"));
            }
            String filename = filenameFromKey(payload.getKey(), "baja.xml");
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_XML)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(payload.getData());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error descargando XML de baja"));
        }
    }

    @GetMapping("/baja/{comprobanteId}/json")
    public ResponseEntity<String> descargarJsonBaja(@PathVariable Long comprobanteId) {
        String traceId = UUID.randomUUID().toString();
        try {
            SunatEvidencePayload payload = comprobanteBajaSunatService.obtenerXmlBaja(comprobanteId, traceId);
            if (payload == null || payload.getData() == null || payload.getData().length == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .contentType(TEXT_PLAIN_UTF8)
                        .body("XML de baja no disponible (evidencia no guardada o no aceptada)");
            }
            JsonNode node = xmlMapper.readTree(payload.getData());
            String json = jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
            return ResponseEntity.ok()
                    .contentType(JSON_UTF8)
                    .body(json);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body("XML de baja no disponible (evidencia no guardada o no aceptada)");
        } catch (Exception ex) {
            String detail = ex.getMessage();
            String message = (detail == null || detail.isBlank())
                    ? "Error convirtiendo XML de baja a JSON"
                    : "Error convirtiendo XML de baja a JSON: " + detail;
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body(message);
        }
    }

    @GetMapping("/baja/{comprobanteId}/zip")
    public ResponseEntity<?> descargarZipBaja(@PathVariable Long comprobanteId) {
        try {
            String traceId = UUID.randomUUID().toString();
            SunatEvidencePayload payload = comprobanteBajaSunatService.obtenerZipBaja(comprobanteId, traceId);
            if (payload == null || payload.getData() == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró ZIP de baja"));
            }
            String filename = filenameFromKey(payload.getKey(), "baja.zip");
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(payload.getData());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error descargando ZIP de baja"));
        }
    }

    private String safeText(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String filenameFromKey(String key, String fallback) {
        if (key == null || key.isBlank()) {
            return fallback;
        }
        int idx = key.lastIndexOf('/');
        if (idx >= 0 && idx + 1 < key.length()) {
            return key.substring(idx + 1);
        }
        return key;
    }
}
