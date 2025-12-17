package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.MovimientoStock;
import com.factura.sistemafactura.service.MovimientoStockService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
@PreAuthorize("hasAuthority('Administrador')")
public class MovimientoStockController {

    private final MovimientoStockService movimientoStockService;

    public MovimientoStockController(MovimientoStockService movimientoStockService) {
        this.movimientoStockService = movimientoStockService;
    }

    @PostMapping
    public ResponseEntity<MovimientoStock> crear(@Validated @RequestBody MovimientoRequest request) {
        return ResponseEntity.ok(movimientoStockService.registrarMovimiento(request));
    }
}
