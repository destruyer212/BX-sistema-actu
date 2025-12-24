package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.service.personas.ConductorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalogos")
public class CatalogoController {

    private final ConductorService conductorService;

    public CatalogoController(ConductorService conductorService) {
        this.conductorService = conductorService;
    }

    @GetMapping("/tipo-persona")
    public ResponseEntity<List<CatalogoItemResponse>> listarTiposPersona() {
        return ResponseEntity.ok(conductorService.listarTiposPersona());
    }

    @GetMapping("/tipo-documento")
    public ResponseEntity<List<CatalogoItemResponse>> listarTiposDocumento() {
        return ResponseEntity.ok(conductorService.listarTiposDocumento());
    }
}
