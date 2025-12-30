package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteBorradorListadoResponse;
import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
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
    public ResponseEntity<?> listarBorradores(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String formaPago,
            @RequestParam(required = false) String tipoPago,
            @RequestParam(required = false) Long vendedorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        boolean pendientesSunat = isPendientesSunat(estado);
        boolean bajasPendientesSunat = isBajasPendientesSunat(estado);
        EstadoComprobanteVenta estadoEnum = parseEstadoFiltro(estado);
        if (estado != null && estadoEnum == null && !pendientesSunat && !bajasPendientesSunat) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Estado inválido. Use BORRADOR, EMITIDA, ANULADO_POR_BAJA, ANULADO_POR_NC o TODOS."));
        }
        TipoComprobanteVenta tipoEnum = parseTipoFiltro(tipo);
        if (tipo != null && tipoEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Tipo inválido. Use FACTURA, BOLETA o TODOS."));
        }
        FormaPagoComprobante formaEnum = parseFormaPagoFiltro(formaPago);
        if (formaPago != null && formaEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Forma de pago inválida. Use CONTADO, CREDITO o TODOS."));
        }
        TipoPagoComprobante tipoPagoEnum = parseTipoPagoFiltro(tipoPago);
        if (tipoPago != null && tipoPagoEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Tipo de pago inválido."));
        }

        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<ComprobanteBorradorListadoResponse> resp = comprobanteVentaService.listarBorradoresFiltrados(
                texto,
                estadoEnum,
                tipoEnum,
                formaEnum,
                tipoPagoEnum,
                vendedorId,
                fechaInicio,
                fechaFin,
                pendientesSunat,
                bajasPendientesSunat,
                pageable
        );
        return ResponseEntity.ok(PageResponse.from(resp));
    }

    @GetMapping("/nd01-elegibles")
    public ResponseEntity<?> listarElegiblesNd01(@RequestParam(required = false) String texto) {
        return ResponseEntity.ok(comprobanteVentaService.listarElegiblesNd01(texto));
    }

    @GetMapping
    public ResponseEntity<?> listarPorEstado(
            @RequestParam(value = "estado", required = false) String estado,
            @RequestParam(value = "tipo", required = false) String tipo,
            @RequestParam(value = "sunatEstado", required = false) String sunatEstado) {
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
        TipoComprobanteVenta tipoEnum = parseTipoFiltro(tipo);
        if (tipo != null && tipoEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Tipo inválido. Use FACTURA, BOLETA o TODOS."));
        }
        SunatEstado sunatEnum = parseSunatEstado(sunatEstado);
        if (sunatEstado != null && sunatEnum == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Estado SUNAT inválido. Use PENDIENTE, ACEPTADA, RECHAZADA o TODOS."));
        }
        return ResponseEntity.ok(comprobanteVentaService.listarPorEstado(estadoEnum, tipoEnum, sunatEnum));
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

    private EstadoComprobanteVenta parseEstadoFiltro(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }
        String normalized = estado.trim().toUpperCase(Locale.ROOT);
        if ("TODOS".equals(normalized)) {
            return null;
        }
        try {
            return EstadoComprobanteVenta.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean isPendientesSunat(String estado) {
        if (estado == null || estado.isBlank()) {
            return false;
        }
        return "PENDIENTE_SUNAT".equalsIgnoreCase(estado.trim());
    }

    private boolean isBajasPendientesSunat(String estado) {
        if (estado == null || estado.isBlank()) {
            return false;
        }
        return "BAJAS_PENDIENTES_SUNAT".equalsIgnoreCase(estado.trim());
    }

    private TipoComprobanteVenta parseTipoFiltro(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }
        String normalized = tipo.trim().toUpperCase(Locale.ROOT);
        if ("TODOS".equals(normalized)) {
            return null;
        }
        try {
            return TipoComprobanteVenta.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private SunatEstado parseSunatEstado(String sunatEstado) {
        if (sunatEstado == null || sunatEstado.isBlank()) {
            return null;
        }
        String normalized = sunatEstado.trim().toUpperCase(Locale.ROOT);
        if ("TODOS".equals(normalized)) {
            return null;
        }
        try {
            return SunatEstado.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private FormaPagoComprobante parseFormaPagoFiltro(String formaPago) {
        if (formaPago == null || formaPago.isBlank()) {
            return null;
        }
        String normalized = formaPago.trim().toUpperCase(Locale.ROOT);
        if ("TODOS".equals(normalized)) {
            return null;
        }
        try {
            return FormaPagoComprobante.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private TipoPagoComprobante parseTipoPagoFiltro(String tipoPago) {
        if (tipoPago == null || tipoPago.isBlank()) {
            return null;
        }
        String normalized = tipoPago.trim().toUpperCase(Locale.ROOT);
        if ("TODOS".equals(normalized)) {
            return null;
        }
        try {
            return TipoPagoComprobante.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
