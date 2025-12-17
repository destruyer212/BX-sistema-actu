package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.repository.AlmacenRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/almacenes")
@PreAuthorize("hasAuthority('Administrador')")
public class AlmacenController {

    private final AlmacenRepository almacenRepository;

    public AlmacenController(AlmacenRepository almacenRepository) {
        this.almacenRepository = almacenRepository;
    }

    @GetMapping
    public ResponseEntity<List<Almacen>> listar() {
        return ResponseEntity.ok(almacenRepository.findAll());
    }
}
