package com.factura.sistemafactura.controller.guia;

import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionSunatListadoResponse;
import com.factura.sistemafactura.service.guias.GuiaRemisionService;
import com.factura.sistemafactura.service.sunat.GuiaRemisionSunatService;
import com.factura.sistemafactura.service.sunat.SunatEvidencePayload;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/guias-remision")
public class GuiaRemisionSunatTestController {

    private static final MediaType TEXT_PLAIN_UTF8 = MediaType.parseMediaType("text/plain; charset=UTF-8");
    private static final MediaType JSON_UTF8 = MediaType.parseMediaType("application/json; charset=UTF-8");

    private final GuiaRemisionService guiaRemisionService;
    private final GuiaRemisionSunatService guiaRemisionSunatService;
    private final ObjectMapper jsonMapper;
    private final XmlMapper xmlMapper;

    public GuiaRemisionSunatTestController(GuiaRemisionService guiaRemisionService,
                                           GuiaRemisionSunatService guiaRemisionSunatService,
                                           ObjectMapper objectMapper) {
        this.guiaRemisionService = guiaRemisionService;
        this.guiaRemisionSunatService = guiaRemisionSunatService;
        this.jsonMapper = objectMapper;
        this.xmlMapper = new XmlMapper();
    }

    @GetMapping("/sunat-test")
    public ResponseEntity<PageResponse<GuiaRemisionSunatListadoResponse>> listarSunat(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String sunatEstado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<GuiaRemisionSunatListadoResponse> result = guiaRemisionService.listarSunatTest(
                texto,
                fechaInicio,
                fechaFin,
                sunatEstado,
                pageable);
        return ResponseEntity.ok(PageResponse.from(result));
    }

    @GetMapping("/{id}/sunat-evidence/signed-xml/raw")
    public ResponseEntity<String> obtenerSignedXmlRaw(@PathVariable Long id) {
        String traceId = UUID.randomUUID().toString();
        try {
            SunatEvidencePayload payload = guiaRemisionSunatService.fetchEvidence(
                    id, GuiaRemisionSunatService.EvidenceFile.SIGNED_XML, traceId);
            if (payload == null || payload.getData() == null || payload.getData().length == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .contentType(TEXT_PLAIN_UTF8)
                        .body("XML no disponible (evidencia no guardada o no aceptada)");
            }
            String xml = new String(payload.getData(), StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .contentType(TEXT_PLAIN_UTF8)
                    .body(xml);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body("XML no disponible (evidencia no guardada o no aceptada)");
        } catch (Exception ex) {
            String detail = ex.getMessage();
            String message = (detail == null || detail.isBlank())
                    ? "Error leyendo XML desde S3"
                    : "Error leyendo XML desde S3: " + detail;
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body(message);
        }
    }

    @GetMapping("/{id}/sunat-evidence/signed-xml/json")
    public ResponseEntity<String> obtenerSignedXmlJson(@PathVariable Long id) {
        String traceId = UUID.randomUUID().toString();
        try {
            SunatEvidencePayload payload = guiaRemisionSunatService.fetchEvidence(
                    id, GuiaRemisionSunatService.EvidenceFile.SIGNED_XML, traceId);
            if (payload == null || payload.getData() == null || payload.getData().length == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .contentType(TEXT_PLAIN_UTF8)
                        .body("XML no disponible (evidencia no guardada o no aceptada)");
            }
            JsonNode node = xmlMapper.readTree(payload.getData());
            String json = jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
            return ResponseEntity.ok()
                    .contentType(JSON_UTF8)
                    .body(json);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body("XML no disponible (evidencia no guardada o no aceptada)");
        } catch (Exception ex) {
            String detail = ex.getMessage();
            String message = (detail == null || detail.isBlank())
                    ? "Error convirtiendo XML a JSON"
                    : "Error convirtiendo XML a JSON: " + detail;
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(TEXT_PLAIN_UTF8)
                    .body(message);
        }
    }
}
