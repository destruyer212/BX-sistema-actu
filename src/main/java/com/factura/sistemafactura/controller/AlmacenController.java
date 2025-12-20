package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.AlmacenRequest;
import com.factura.sistemafactura.dto.AlmacenResponse;
import com.factura.sistemafactura.service.AlmacenService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/almacenes")
public class AlmacenController {

    private final AlmacenService almacenService;

    public AlmacenController(AlmacenService almacenService) {
        this.almacenService = almacenService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ALMACEN_VER')")
    public ResponseEntity<Page<AlmacenResponse>> listar(@RequestParam(value = "nombre", required = false) String nombre,
                                                       @RequestParam(value = "ubicacion", required = false) String ubicacion,
                                                       @RequestParam(value = "estado", required = false) String estado,
                                                       Pageable pageable) {
        return ResponseEntity.ok(almacenService.listar(nombre, ubicacion, estado, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ALMACEN_CREAR')")
    public ResponseEntity<AlmacenResponse> crear(@Validated @RequestBody AlmacenRequest request) {
        return ResponseEntity.ok(almacenService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ALMACEN_EDITAR')")
    public ResponseEntity<AlmacenResponse> actualizar(@PathVariable Long id,
                                                      @Validated @RequestBody AlmacenRequest request) {
        return ResponseEntity.ok(almacenService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('ALMACEN_INACTIVAR')")
    public ResponseEntity<AlmacenResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(almacenService.toggleEstado(id));
    }

    @GetMapping("/activos")
    @PreAuthorize("hasAuthority('ALMACEN_VER')")
    public ResponseEntity<List<AlmacenResponse>> activos() {
        return ResponseEntity.ok(almacenService.listarActivos());
    }
}
