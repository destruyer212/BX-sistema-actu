package com.factura.sistemafactura.controller.personas;

import com.factura.sistemafactura.dto.personas.clientes.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.personas.clientes.ClienteRequest;
import com.factura.sistemafactura.dto.personas.clientes.ClienteResponse;
import com.factura.sistemafactura.service.personas.ClienteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLIENTE_VER')")
    public ResponseEntity<List<ClienteResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                       @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(clienteService.listar(termino, estado));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENTE_VER')")
    public ResponseEntity<ClienteResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.obtener(id));
    }

    @GetMapping("/catalogos")
    @PreAuthorize("hasAuthority('CLIENTE_VER')")
    public ResponseEntity<ClienteCatalogosResponse> catalogos() {
        return ResponseEntity.ok(clienteService.obtenerCatalogos());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CLIENTE_CREAR')")
    public ResponseEntity<ClienteResponse> crear(@Validated @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENTE_EDITAR')")
    public ResponseEntity<ClienteResponse> actualizar(@PathVariable Long id,
                                                     @Validated @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('CLIENTE_INACTIVAR')")
    public ResponseEntity<ClienteResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.toggleEstado(id));
    }
}
