package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaBajaRequest;
import com.factura.sistemafactura.dto.sunat.ComprobanteBajaSunatResponse;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatBajaException;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/sunat")
public class ComprobanteBajaSunatController {

    private final ComprobanteBajaSunatService comprobanteBajaSunatService;

    public ComprobanteBajaSunatController(ComprobanteBajaSunatService comprobanteBajaSunatService) {
        this.comprobanteBajaSunatService = comprobanteBajaSunatService;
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
            Path path = comprobanteBajaSunatService.obtenerRutaCdrBaja(comprobanteId);
            if (path == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró CDR de baja"));
            }
            Resource resource = new FileSystemResource(path);
            if (!resource.exists()) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró CDR de baja"));
            }
            String filename = path.getFileName() != null ? path.getFileName().toString() : "cdr-baja.zip";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);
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
            Path path = comprobanteBajaSunatService.obtenerRutaXmlBaja(comprobanteId);
            if (path == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró XML de baja"));
            }
            Resource resource = new FileSystemResource(path);
            if (!resource.exists()) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró XML de baja"));
            }
            String filename = path.getFileName() != null ? path.getFileName().toString() : "baja.xml";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_XML)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error descargando XML de baja"));
        }
    }

    @GetMapping("/baja/{comprobanteId}/zip")
    public ResponseEntity<?> descargarZipBaja(@PathVariable Long comprobanteId) {
        try {
            Path path = comprobanteBajaSunatService.obtenerRutaZipBaja(comprobanteId);
            if (path == null) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró ZIP de baja"));
            }
            Resource resource = new FileSystemResource(path);
            if (!resource.exists()) {
                return ResponseEntity.status(404).body(Map.of("message", "No se encontró ZIP de baja"));
            }
            String filename = path.getFileName() != null ? path.getFileName().toString() : "baja.zip";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error descargando ZIP de baja"));
        }
    }

    private String safeText(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
