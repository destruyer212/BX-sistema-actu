package com.factura.sistemafactura.controller.personas;

import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioCatalogosResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioRequest;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.repository.personas.FuncionarioRepository;
import com.factura.sistemafactura.service.personas.FuncionarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {

    private final FuncionarioRepository funcionarioRepository;
    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioRepository funcionarioRepository,
                                 FuncionarioService funcionarioService) {
        this.funcionarioRepository = funcionarioRepository;
        this.funcionarioService = funcionarioService;
    }

    @GetMapping
    public ResponseEntity<List<FuncionarioResponse>> listar(@RequestParam(value = "q", required = false) String termino,
                                                            @RequestParam(value = "estado", required = false) String estado) {
        return ResponseEntity.ok(funcionarioService.listar(termino, estado));
    }

    @GetMapping("/catalogos")
    public ResponseEntity<FuncionarioCatalogosResponse> obtenerCatalogos() {
        return ResponseEntity.ok(funcionarioService.obtenerCatalogos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FuncionarioResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(funcionarioService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<FuncionarioResponse> crear(@RequestBody FuncionarioRequest request) {
        return ResponseEntity.ok(funcionarioService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FuncionarioResponse> actualizar(@PathVariable Long id, @RequestBody FuncionarioRequest request) {
        return ResponseEntity.ok(funcionarioService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    public ResponseEntity<FuncionarioResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(funcionarioService.toggleEstado(id));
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
