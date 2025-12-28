package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.dto.facturacion.notas.credito.NotaCreditoSunatAceptadoResponse;
import com.factura.sistemafactura.service.facturacion.NotaCreditoService;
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
@RequestMapping("/api/notas-credito")
public class NotaCreditoSunatAceptadosController {

    private final NotaCreditoService notaCreditoService;

    public NotaCreditoSunatAceptadosController(NotaCreditoService notaCreditoService) {
        this.notaCreditoService = notaCreditoService;
    }

    @GetMapping("/aceptadas-sunat")
    public ResponseEntity<PageResponse<NotaCreditoSunatAceptadoResponse>> listarAceptadas(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String serie,
            @RequestParam(required = false) String correlativo,
            @RequestParam(required = false) String numero,
            @RequestParam(required = false) String receptorNumDoc,
            @RequestParam(required = false) String receptorNombre,
            @RequestParam(required = false) String estadoSunat,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<NotaCreditoSunatAceptadoResponse> result = notaCreditoService.listarAceptadasSunat(
                texto,
                fechaInicio,
                fechaFin,
                serie,
                correlativo,
                numero,
                receptorNumDoc,
                receptorNombre,
                estadoSunat,
                pageable);
        return ResponseEntity.ok(PageResponse.from(result));
    }
}
