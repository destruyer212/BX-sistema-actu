package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-movimiento")
public class TipoMovimientoController {

    private final TipoMovimientoRepository tipoMovimientoRepository;

    public TipoMovimientoController(TipoMovimientoRepository tipoMovimientoRepository) {
        this.tipoMovimientoRepository = tipoMovimientoRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<TipoMovimiento>> listar() {
        return ResponseEntity.ok(tipoMovimientoRepository.findAll());
    }
}
