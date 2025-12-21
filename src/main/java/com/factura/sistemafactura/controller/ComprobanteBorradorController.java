package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ComprobanteBorradorListadoResponse;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.service.ComprobanteVentaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteBorradorController {

    private final ComprobanteVentaService comprobanteVentaService;

    public ComprobanteBorradorController(ComprobanteVentaService comprobanteVentaService) {
        this.comprobanteVentaService = comprobanteVentaService;
    }

    @GetMapping("/borradores")
    public ResponseEntity<List<ComprobanteBorradorListadoResponse>> listarBorradores() {
        return ResponseEntity.ok(comprobanteVentaService.listarPorEstado(EstadoComprobanteVenta.BORRADOR));
    }

    @GetMapping
    public ResponseEntity<?> listarPorEstado(
            @RequestParam("estado") String estado) {
        EstadoComprobanteVenta estadoEnum = parseEstado(estado);
        if (estadoEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Estado inválido. Use BORRADOR, EMITIDA o ANULADA."));
        }
        return ResponseEntity.ok(comprobanteVentaService.listarPorEstado(estadoEnum));
    }

    private EstadoComprobanteVenta parseEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }
        try {
            return EstadoComprobanteVenta.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
