package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.FuncionarioCatalogosResponse;
import com.factura.sistemafactura.dto.FuncionarioRequest;
import com.factura.sistemafactura.dto.FuncionarioResponse;
import com.factura.sistemafactura.service.FuncionarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FUNCIONARIO_VER')")
    public ResponseEntity<List<FuncionarioResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                            @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(funcionarioService.listar(termino, estado));
    }

    @GetMapping("/catalogos")
    @PreAuthorize("hasAuthority('FUNCIONARIO_VER')")
    public ResponseEntity<FuncionarioCatalogosResponse> catalogos() {
        return ResponseEntity.ok(funcionarioService.obtenerCatalogos());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('FUNCIONARIO_CREAR')")
    public ResponseEntity<FuncionarioResponse> crear(@Validated @RequestBody FuncionarioRequest request) {
        return ResponseEntity.ok(funcionarioService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('FUNCIONARIO_EDITAR')")
    public ResponseEntity<FuncionarioResponse> actualizar(@PathVariable Long id,
                                                          @Validated @RequestBody FuncionarioRequest request) {
        return ResponseEntity.ok(funcionarioService.actualizar(id, request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('FUNCIONARIO_VER')")
    public ResponseEntity<FuncionarioResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(funcionarioService.obtenerPorId(id));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('FUNCIONARIO_INACTIVAR')")
    public ResponseEntity<FuncionarioResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(funcionarioService.toggleEstado(id));
    }
}
