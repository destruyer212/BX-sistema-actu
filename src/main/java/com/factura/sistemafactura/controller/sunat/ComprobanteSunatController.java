package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.sunat.ComprobanteSunatResponse;
import com.factura.sistemafactura.service.sunat.ComprobanteSunatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteSunatController {

    private final ComprobanteSunatService comprobanteSunatService;

    public ComprobanteSunatController(ComprobanteSunatService comprobanteSunatService) {
        this.comprobanteSunatService = comprobanteSunatService;
    }

    @PostMapping("/{id}/enviar-sunat")
    public ResponseEntity<?> enviarSunat(@PathVariable Long id) {
        try {
            ComprobanteSunatResponse resp = comprobanteSunatService.enviarSunat(id);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        } catch (ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatus()).body(Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error enviando a SUNAT"));
        }
    }
}
