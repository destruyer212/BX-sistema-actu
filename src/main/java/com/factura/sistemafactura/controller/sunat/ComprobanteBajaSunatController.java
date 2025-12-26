package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaBajaRequest;
import com.factura.sistemafactura.dto.sunat.ComprobanteBajaSunatResponse;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatBajaException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    private String safeText(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
