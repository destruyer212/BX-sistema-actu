package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.Funcionario;
import com.factura.sistemafactura.repository.FuncionarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {

    private final FuncionarioRepository funcionarioRepository;

    public FuncionarioController(FuncionarioRepository funcionarioRepository) {
        this.funcionarioRepository = funcionarioRepository;
    }

    @GetMapping("/vendedores")
    public ResponseEntity<List<Map<String, Object>>> listarVendedores() {
        List<Map<String, Object>> data = funcionarioRepository.findByEstado(EstadoRegistro.ACTIVO).stream()
                .filter(f -> f.getTipoFuncionario() != null && f.getTipoFuncionario().getId() != null
                        && f.getTipoFuncionario().getId() == 4L)
                .map(this::map)
                .collect(Collectors.toList());
        return ResponseEntity.ok(data);
    }

    private Map<String, Object> map(Funcionario f) {
        String nombreCompleto = String.join(" ",
                f.getApellidoPaterno() != null ? f.getApellidoPaterno() : "",
                f.getApellidoMaterno() != null ? f.getApellidoMaterno() : "",
                f.getNombres() != null ? f.getNombres() : "").trim();
        return Map.of(
                "id", f.getId(),
                "nombreCompleto", nombreCompleto.isBlank() ? f.getNombres() : nombreCompleto
        );
    }
}
