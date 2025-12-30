package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.kardex.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoAprobacionRequest;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoCancelacionRequest;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoStockController {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 200;

    private final MovimientoStockService movimientoStockService;

    public MovimientoStockController(MovimientoStockService movimientoStockService) {
        this.movimientoStockService = movimientoStockService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<KardexMovimientoResponse> crear(@Validated @RequestBody MovimientoRequest request) {
        return ResponseEntity.ok(movimientoStockService.registrarMovimiento(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<PageResponse<KardexMovimientoResponse>> listar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long almacenId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) List<Long> tipoMovimientoIds,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        int safePage = page != null && page >= 0 ? page : 0;
        int safeSize = size != null && size > 0 ? Math.min(size, MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;
        Sort sortSpec = resolveSort(sort);
        Page<KardexMovimientoResponse> result = movimientoStockService.listar(texto, almacenId, fechaInicio, fechaFin,
                tipoMovimientoIds, parseEstado(estado), PageRequest.of(safePage, safeSize, sortSpec));
        return ResponseEntity.ok(PageResponse.from(result));
    }

    @PostMapping("/{movimientoId}/aprobar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_APROBAR')")
    public ResponseEntity<KardexMovimientoResponse> aprobar(@PathVariable Long movimientoId,
            @RequestBody(required = false) MovimientoAprobacionRequest request) {
        String motivo = request != null ? request.getMotivoAprobacion() : null;
        return ResponseEntity.ok(movimientoStockService.aprobarMovimiento(movimientoId, motivo));
    }

    @PostMapping("/{movimientoId}/cancelar")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CANCELAR')")
    public ResponseEntity<KardexMovimientoResponse> cancelar(@PathVariable Long movimientoId,
            @RequestBody MovimientoCancelacionRequest request) {
        String motivo = request != null ? request.getMotivoCancelacion() : null;
        return ResponseEntity.ok(movimientoStockService.cancelarMovimiento(movimientoId, motivo));
    }

    @GetMapping("/{movimientoId}/comprobantes")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<String>> listarComprobantes(@PathVariable Long movimientoId) {
        return ResponseEntity.ok(movimientoStockService.listarComprobantes(movimientoId));
    }

    private EstadoMovimiento parseEstado(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return EstadoMovimiento.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.desc("fechaMovimiento"), Sort.Order.desc("id"));
        }
        String[] parts = sort.trim().split(",");
        String field = parts.length > 0 ? parts[0].trim() : "fechaMovimiento";
        if (!isSortableField(field)) {
            field = "fechaMovimiento";
        }
        Sort.Direction dir = Sort.Direction.DESC;
        if (parts.length > 1) {
            try {
                dir = Sort.Direction.fromString(parts[1].trim());
            } catch (IllegalArgumentException ex) {
                dir = Sort.Direction.DESC;
            }
        }
        return Sort.by(new Sort.Order(dir, field), Sort.Order.desc("id"));
    }

    private boolean isSortableField(String field) {
        return "fechaMovimiento".equals(field) || "id".equals(field);
    }
}
