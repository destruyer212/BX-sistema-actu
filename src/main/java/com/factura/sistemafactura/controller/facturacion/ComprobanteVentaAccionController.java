package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorUpdateRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaBajaRequest;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
import com.factura.sistemafactura.service.facturacion.NotaPedidoService;
import com.factura.sistemafactura.service.sunat.ComprobanteBajaSunatService;
import com.factura.sistemafactura.service.sunat.SunatBajaException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping({"/api/comprobantes", "/api/comprobante-venta"})
public class ComprobanteVentaAccionController {

    private final NotaPedidoService notaPedidoService;
    private final ComprobanteVentaService comprobanteVentaService;
    private final ComprobanteBajaSunatService comprobanteBajaSunatService;

    public ComprobanteVentaAccionController(NotaPedidoService notaPedidoService,
            ComprobanteVentaService comprobanteVentaService,
            ComprobanteBajaSunatService comprobanteBajaSunatService) {
        this.notaPedidoService = notaPedidoService;
        this.comprobanteVentaService = comprobanteVentaService;
        this.comprobanteBajaSunatService = comprobanteBajaSunatService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.obtener(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/{id}/nd01-resumen")
    public ResponseEntity<?> obtenerResumenNd01(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.obtenerResumenNd01(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/{id}/nota-credito-prefill")
    public ResponseEntity<?> obtenerNotaCreditoPrefill(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.obtenerNotaCreditoPrefill(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/{id}/para-nota-credito")
    public ResponseEntity<?> obtenerParaNotaCredito(@PathVariable Long id) {
        return obtenerNotaCreditoPrefill(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id,
            @Validated @RequestBody ComprobanteBorradorUpdateRequest request) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.actualizarBorrador(id, request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/emitir")
    public ResponseEntity<?> emitir(@PathVariable Long id) {
        try {
            ComprobanteVentaResponse resp = notaPedidoService.emitirBorrador(id);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/anular")
    public ResponseEntity<?> anular(@PathVariable Long id,
            @RequestBody(required = false) ComprobanteVentaBajaRequest request) {
        try {
            String motivo = request != null ? request.getMotivo() : null;
            String codigo = request != null ? request.getCodigo() : null;
            var resp = comprobanteBajaSunatService.enviarBaja(id, motivo, codigo);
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
        }
    }

    private String safeText(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
