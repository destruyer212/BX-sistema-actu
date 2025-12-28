package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteSunatBajaResponse;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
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
@RequestMapping("/api/comprobantes")
public class ComprobanteSunatBajasController {

    private final ComprobanteVentaService comprobanteVentaService;

    public ComprobanteSunatBajasController(ComprobanteVentaService comprobanteVentaService) {
        this.comprobanteVentaService = comprobanteVentaService;
    }

    @GetMapping("/bajas")
    public ResponseEntity<PageResponse<ComprobanteSunatBajaResponse>> listarBajas(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size < 1 ? 30 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<ComprobanteSunatBajaResponse> result = comprobanteVentaService.listarBajasSunat(
                texto,
                fechaInicio,
                fechaFin,
                pageable);
        return ResponseEntity.ok(PageResponse.from(result));
    }
}
