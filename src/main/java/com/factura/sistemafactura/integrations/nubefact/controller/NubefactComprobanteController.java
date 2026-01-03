package com.factura.sistemafactura.integrations.nubefact.controller;

import com.factura.sistemafactura.integrations.nubefact.service.NubefactService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controlador REST para enviar comprobantes a Nubefact.
 */
@RestController
@RequestMapping("/api/comprobante-venta")
public class NubefactComprobanteController {

    private final NubefactService nubefactService; // logica de envio Nubefact

    // Crea el controlador con el servicio inyectado.
    public NubefactComprobanteController(NubefactService nubefactService) {
        this.nubefactService = nubefactService;
    }

    // Envia comprobante emitido a Nubefact/SUNAT.
    @PostMapping("/{id}/sunat")
    public ResponseEntity<?> enviar(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(nubefactService.enviarFactura(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404).body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        } catch (RuntimeException ex) {
            return ResponseEntity.status(502).body(Map.of("message", ex.getMessage()));
        }
    }
}
