package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorListadoResponse;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
            @RequestParam(value = "estado", required = false) String estado) {
        if (isCancelados(estado)) {
            return ResponseEntity.ok(comprobanteVentaService.listarCancelados());
        }
        EstadoComprobanteVenta estadoEnum = parseEstado(estado);
        if (estadoEnum == null) {
            if (estado == null || estado.isBlank()) {
                return ResponseEntity.ok(comprobanteVentaService.listarTodos());
            }
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Estado inválido. Use BORRADOR, EMITIDA, ANULADO_POR_BAJA o ANULADO_POR_NC."));
        }
        return ResponseEntity.ok(comprobanteVentaService.listarPorEstado(estadoEnum));
    }

    @GetMapping("/page")
    public ResponseEntity<?> listarPorEstadoPaginado(
            @RequestParam("estado") String estado,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        if (isCancelados(estado)) {
            int safePage = page == null || page < 0 ? 0 : page;
            int safeSize = size == null || size < 1 ? 50 : size;
            Pageable pageable = PageRequest.of(safePage, safeSize);
            Page<ComprobanteBorradorListadoResponse> resp = comprobanteVentaService.listarCancelados(pageable);
            return ResponseEntity.ok(resp);
        }
        EstadoComprobanteVenta estadoEnum = parseEstado(estado);
        if (estadoEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Estado inválido. Use BORRADOR, EMITIDA, ANULADO_POR_BAJA o ANULADO_POR_NC."));
        }
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 50 : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<ComprobanteBorradorListadoResponse> resp = comprobanteVentaService.listarPorEstado(estadoEnum, pageable);
        return ResponseEntity.ok(resp);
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

    private boolean isCancelados(String estado) {
        if (estado == null || estado.isBlank()) {
            return false;
        }
        String normalized = estado.trim().toUpperCase(Locale.ROOT);
        return "ANULADOS".equals(normalized) || "CANCELADOS".equals(normalized);
    }
}
