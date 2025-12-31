package com.factura.sistemafactura.controller.dashboard;

import com.factura.sistemafactura.dto.dashboard.DashboardActividadResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardSeriesResponse;
import com.factura.sistemafactura.dto.dashboard.DashboardSummaryResponse;
import com.factura.sistemafactura.service.dashboard.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<?> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) Long almacenId) {
        try {
            DashboardSummaryResponse resp = dashboardService.obtenerResumen(fechaInicio, fechaFin, vendedorId, almacenId);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error obteniendo resumen"));
        }
    }

    @GetMapping("/timeseries")
    public ResponseEntity<?> timeseries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String agrupacion,
            @RequestParam(required = false) String metrica,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) Long almacenId) {
        try {
            DashboardSeriesResponse resp = dashboardService.obtenerTimeSeries(
                    fechaInicio, fechaFin, vendedorId, almacenId, agrupacion, metrica);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error obteniendo serie"));
        }
    }

    @GetMapping("/ranking")
    public ResponseEntity<?> ranking(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String dimension,
            @RequestParam(required = false) String metrica,
            @RequestParam(required = false) Integer top,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) Long almacenId) {
        try {
            DashboardSeriesResponse resp = dashboardService.obtenerRanking(
                    fechaInicio, fechaFin, vendedorId, almacenId, dimension, metrica, top);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error obteniendo ranking"));
        }
    }

    @GetMapping("/distribution")
    public ResponseEntity<?> distribution(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) Long almacenId) {
        try {
            DashboardSeriesResponse resp = dashboardService.obtenerDistribucion(
                    fechaInicio, fechaFin, vendedorId, almacenId, tipo);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error obteniendo distribucion"));
        }
    }

    @GetMapping("/actividades-recientes")
    public ResponseEntity<?> actividadesRecientes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) Long almacenId,
            @RequestParam(required = false) String tipos,
            @RequestParam(required = false) Integer offset,
            @RequestParam(required = false) Integer limit) {
        try {
            List<DashboardActividadResponse> resp = dashboardService.obtenerActividadesRecientes(
                    desde, hasta, vendedorId, almacenId, tipos, offset, limit);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", "Error obteniendo actividades"));
        }
    }
}
