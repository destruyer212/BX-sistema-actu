package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaRequest;
import com.factura.sistemafactura.dto.facturacion.comprobante.ComprobanteVentaResponse;
import com.factura.sistemafactura.service.facturacion.ComprobanteVentaService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/comprobantes", "/api/comprobantes-venta"})
public class ComprobanteVentaController {

    private final ComprobanteVentaService comprobanteVentaService;

    public ComprobanteVentaController(ComprobanteVentaService comprobanteVentaService) {
        this.comprobanteVentaService = comprobanteVentaService;
    }

    @PostMapping
    public ResponseEntity<ComprobanteVentaResponse> emitir(@Validated @RequestBody ComprobanteVentaRequest request) {
        return ResponseEntity.ok(comprobanteVentaService.emitir(request));
    }
}
