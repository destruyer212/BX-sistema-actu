package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.sunat.SunatDebugResponse;
import com.factura.sistemafactura.service.sunat.ComprobanteSunatService;
import com.factura.sistemafactura.config.properties.SunatProperties;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteSunatDebugController {

    private final ComprobanteSunatService comprobanteSunatService;
    private final SunatProperties sunatProperties;
    private final Environment environment;

    public ComprobanteSunatDebugController(ComprobanteSunatService comprobanteSunatService,
                                           SunatProperties sunatProperties,
                                           Environment environment) {
        this.comprobanteSunatService = comprobanteSunatService;
        this.sunatProperties = sunatProperties;
        this.environment = environment;
    }

    @GetMapping("/{id}/sunat-debug")
    public ResponseEntity<SunatDebugResponse> sunatDebug(@PathVariable Long id) {
        assertDebugEnabled();
        return ResponseEntity.ok(comprobanteSunatService.obtenerSunatDebug(id));
    }

    @GetMapping("/{id}/sunat-evidence/signed-xml")
    public ResponseEntity<String> descargarSignedXml(@PathVariable Long id) {
        assertDebugEnabled();
        Path path = comprobanteSunatService.resolveEvidenceFile(id, ComprobanteSunatService.EvidenceFile.SIGNED_XML);
        if (path == null || !Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Signed XML no encontrado");
        }
        try {
            String xml = Files.readString(path);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_XML);
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + path.getFileName() + "\"");
            return new ResponseEntity<>(xml, headers, HttpStatus.OK);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer signed XML");
        }
    }

    @GetMapping("/{id}/sunat-evidence/zip")
    public ResponseEntity<byte[]> descargarZip(@PathVariable Long id) {
        assertDebugEnabled();
        Path path = comprobanteSunatService.resolveEvidenceFile(id, ComprobanteSunatService.EvidenceFile.ZIP);
        return buildZipResponse(path, "ZIP no encontrado");
    }

    @GetMapping("/{id}/sunat-evidence/cdr")
    public ResponseEntity<byte[]> descargarCdr(@PathVariable Long id) {
        assertDebugEnabled();
        Path path = comprobanteSunatService.resolveEvidenceFile(id, ComprobanteSunatService.EvidenceFile.CDR_ZIP);
        return buildZipResponse(path, "CDR no encontrado");
    }

    private ResponseEntity<byte[]> buildZipResponse(Path path, String notFoundMessage) {
        if (path == null || !Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage);
        }
        try {
            byte[] data = Files.readAllBytes(path);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/zip"));
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + path.getFileName() + "\"");
            return new ResponseEntity<>(data, headers, HttpStatus.OK);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer evidencia");
        }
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
