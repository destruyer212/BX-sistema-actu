package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.service.sunat.NotaSunatService;
import com.factura.sistemafactura.service.sunat.SunatEvidencePayload;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.UUID;

@RestController
@RequestMapping("/api/notas-credito")
public class NotaCreditoSunatDebugController {

    private final NotaSunatService notaSunatService;
    private final SunatProperties sunatProperties;
    private final Environment environment;

    public NotaCreditoSunatDebugController(NotaSunatService notaSunatService,
            SunatProperties sunatProperties,
            Environment environment) {
        this.notaSunatService = notaSunatService;
        this.sunatProperties = sunatProperties;
        this.environment = environment;
    }

    @GetMapping("/{id}/sunat-evidence/signed-xml")
    public ResponseEntity<String> descargarSignedXml(@PathVariable Long id) {
        assertDebugEnabled();
        String traceId = UUID.randomUUID().toString();
        SunatEvidencePayload payload = notaSunatService.fetchNotaCreditoEvidence(id, NotaSunatService.EvidenceFile.SIGNED_XML, traceId);
        if (payload == null || payload.getData() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Signed XML no encontrado");
        }
        try {
            String xml = new String(payload.getData(), java.nio.charset.StandardCharsets.UTF_8);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_XML);
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filenameFromKey(payload.getKey(), "signed.xml") + "\"");
            return new ResponseEntity<>(xml, headers, HttpStatus.OK);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer signed XML");
        }
    }

    @GetMapping("/{id}/sunat-evidence/zip")
    public ResponseEntity<byte[]> descargarZip(@PathVariable Long id) {
        assertDebugEnabled();
        String traceId = UUID.randomUUID().toString();
        SunatEvidencePayload payload = notaSunatService.fetchNotaCreditoEvidence(id, NotaSunatService.EvidenceFile.ZIP, traceId);
        return buildZipResponse(payload, "ZIP no encontrado");
    }

    @GetMapping("/{id}/sunat-evidence/cdr")
    public ResponseEntity<byte[]> descargarCdr(@PathVariable Long id) {
        assertDebugEnabled();
        String traceId = UUID.randomUUID().toString();
        SunatEvidencePayload payload = notaSunatService.fetchNotaCreditoEvidence(id, NotaSunatService.EvidenceFile.CDR_ZIP, traceId);
        return buildZipResponse(payload, "CDR no encontrado");
    }

    private ResponseEntity<byte[]> buildZipResponse(SunatEvidencePayload payload, String notFoundMessage) {
        if (payload == null || payload.getData() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage);
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/zip"));
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filenameFromKey(payload.getKey(), "evidencia.zip") + "\"");
            return new ResponseEntity<>(payload.getData(), headers, HttpStatus.OK);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer evidencia");
        }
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

    private void assertDebugEnabled() {
        boolean profileDev = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> "dev".equalsIgnoreCase(p));
        boolean debugEnabled = sunatProperties.getDebug() != null && sunatProperties.getDebug().isEnabled();
        if (!debugEnabled && !profileDev) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "SUNAT debug disabled");
        }
    }
}
