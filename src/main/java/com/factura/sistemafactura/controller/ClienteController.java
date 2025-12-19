package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.ClienteRequest;
import com.factura.sistemafactura.dto.ClienteResponse;
import com.factura.sistemafactura.service.ClienteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasAuthority('Administrador')")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                       @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(clienteService.listar(termino, estado));
    }

    @GetMapping("/catalogos")
    public ResponseEntity<ClienteCatalogosResponse> catalogos() {
        return ResponseEntity.ok(clienteService.obtenerCatalogos());
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> crear(@Validated @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> actualizar(@PathVariable Long id,
                                                     @Validated @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    public ResponseEntity<ClienteResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.toggleEstado(id));
    }
}
