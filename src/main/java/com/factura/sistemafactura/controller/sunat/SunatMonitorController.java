package com.factura.sistemafactura.controller.sunat;

import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.dto.sunat.SunatMonitorItemResponse;
import com.factura.sistemafactura.service.sunat.SunatMonitorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/sunat")
public class SunatMonitorController {

    private final SunatMonitorService sunatMonitorService;

    public SunatMonitorController(SunatMonitorService sunatMonitorService) {
        this.sunatMonitorService = sunatMonitorService;
    }

    @GetMapping("/monitor")
    public ResponseEntity<PageResponse<SunatMonitorItemResponse>> listar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String tipoDocumento,
            @RequestParam(required = false) String estadoSunat,
            @RequestParam(required = false) String estadoInterno,
            @RequestParam(required = false) String bajaEstado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long almacenId,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) String formaPago,
            @RequestParam(required = false) String tipoPago,
            @RequestParam(required = false) Boolean conEvidencia,
            @RequestParam(required = false) Boolean usarFechaRespuesta,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {

        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<SunatMonitorItemResponse> result = sunatMonitorService.listarMonitor(
                texto,
                tipoDocumento,
                estadoSunat,
                estadoInterno,
                bajaEstado,
                fechaInicio,
                fechaFin,
                almacenId,
                usuarioId,
                formaPago,
                tipoPago,
                conEvidencia,
                usarFechaRespuesta,
                pageable);

        return ResponseEntity.ok(PageResponse.from(result));
    }
}
