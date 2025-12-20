package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.NotaCreditoRequest;
import com.factura.sistemafactura.dto.NotaCreditoResponse;
import com.factura.sistemafactura.service.NotaCreditoService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notas-credito")
public class NotaCreditoController {

    private final NotaCreditoService notaCreditoService;

    public NotaCreditoController(NotaCreditoService notaCreditoService) {
        this.notaCreditoService = notaCreditoService;
    }

    @PostMapping
    public ResponseEntity<NotaCreditoResponse> emitir(@Validated @RequestBody NotaCreditoRequest request) {
        return ResponseEntity.ok(notaCreditoService.emitir(request));
    }
}
