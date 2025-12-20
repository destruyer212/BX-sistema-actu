package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.CatalogoItemResponse;
import com.factura.sistemafactura.dto.TipoFuncionarioRequest;
import com.factura.sistemafactura.dto.TipoFuncionarioResponse;
import com.factura.sistemafactura.service.TipoFuncionarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-funcionario")
public class TipoFuncionarioController {

    private final TipoFuncionarioService tipoFuncionarioService;

    public TipoFuncionarioController(TipoFuncionarioService tipoFuncionarioService) {
        this.tipoFuncionarioService = tipoFuncionarioService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FUNCIONARIO_VER')")
    public ResponseEntity<List<CatalogoItemResponse>> listar() {
        return ResponseEntity.ok(tipoFuncionarioService.listarActivos());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PARAMETROS_GESTIONAR')")
    public ResponseEntity<TipoFuncionarioResponse> crear(@Validated @RequestBody TipoFuncionarioRequest request) {
        return ResponseEntity.ok(tipoFuncionarioService.crear(request));
    }
}
