package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.service.sunat.NotaSunatService;
import com.factura.sistemafactura.service.sunat.SunatEvidencePayload;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/notas-credito")
public class NotaCreditoSunatEvidenceController {

    private static final MediaType TEXT_PLAIN_UTF8 = MediaType.parseMediaType("text/plain; charset=UTF-8");
    private static final MediaType JSON_UTF8 = MediaType.parseMediaType("application/json; charset=UTF-8");

    private final NotaSunatService notaSunatService;
    private final ObjectMapper jsonMapper;
    private final XmlMapper xmlMapper;

    public NotaCreditoSunatEvidenceController(NotaSunatService notaSunatService, ObjectMapper objectMapper) {
        this.notaSunatService = notaSunatService;
        this.jsonMapper = objectMapper;
        this.xmlMapper = new XmlMapper();
    }

    @GetMapping("/{id}/sunat-evidence/signed-xml/raw")
    public ResponseEntity<String> obtenerSignedXmlRaw(@PathVariable Long id) {
        String traceId = UUID.randomUUID().toString();
        try {
            SunatEvidencePayload payload = notaSunatService.fetchNotaCreditoEvidence(
                    id, NotaSunatService.EvidenceFile.SIGNED_XML, traceId);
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
            SunatEvidencePayload payload = notaSunatService.fetchNotaCreditoEvidence(
                    id, NotaSunatService.EvidenceFile.SIGNED_XML, traceId);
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
