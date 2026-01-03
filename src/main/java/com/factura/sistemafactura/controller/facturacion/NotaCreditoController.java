package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.notas.base.NotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.NotaResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoDisponibilidadResponse;
import com.factura.sistemafactura.service.facturacion.NotaCreditoService;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;

@RestController
@RequestMapping("/api/notas-credito")
public class NotaCreditoController {

    private final NotaCreditoService notaCreditoService;
    private final ComprobanteVentaService comprobanteVentaService;

    public NotaCreditoController(NotaCreditoService notaCreditoService,
            ComprobanteVentaService comprobanteVentaService) {
        this.notaCreditoService = notaCreditoService;
        this.comprobanteVentaService = comprobanteVentaService;
    }

    @GetMapping
    public ResponseEntity<List<NotaListResponse>> listar(
            @RequestParam(value = "texto", required = false) String texto,
            @RequestParam(value = "cliente", required = false) String cliente,
            @RequestParam(value = "fechaInicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "motivoCodigo", required = false) String motivoCodigo) {
        return ResponseEntity.ok(notaCreditoService.listar(texto, cliente, fechaInicio, fechaFin,
                motivoCodigo));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(notaCreditoService.obtener(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/preload")
    public ResponseEntity<?> preload(@RequestParam("comprobanteId") Long comprobanteId) {
        try {
            return ResponseEntity.ok(comprobanteVentaService.obtenerNotaCreditoPrefill(comprobanteId));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<?> disponibilidad(@RequestParam("comprobanteId") Long comprobanteId) {
        try {
            List<NotaCreditoDisponibilidadResponse> resp = notaCreditoService.obtenerDisponibilidad(comprobanteId);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/borrador")
    public ResponseEntity<?> guardarBorrador(@RequestBody NotaRequest request) {
        try {
            NotaResponse resp = notaCreditoService.guardarBorrador(request);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/emitir")
    public ResponseEntity<?> emitir(@RequestBody NotaRequest request) {
        try {
            NotaResponse resp = notaCreditoService.emitir(request);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/emitir")
    public ResponseEntity<?> emitirPorId(@PathVariable Long id) {
        try {
            NotaResponse resp = notaCreditoService.emitirPorId(id);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("message", ex.getMessage()));
        }
    }

}
