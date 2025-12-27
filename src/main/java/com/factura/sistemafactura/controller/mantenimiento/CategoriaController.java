package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.catalogos.CategoriaRequest;
import com.factura.sistemafactura.dto.catalogos.CategoriaResponse;
import com.factura.sistemafactura.service.catalogos.CategoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CATEGORIA_VER')")
    public ResponseEntity<Page<CategoriaResponse>> listar(@RequestParam(value = "nombre", required = false) String nombre,
                                                          @RequestParam(value = "estado", required = false) String estado,
                                                          Pageable pageable) {
        return ResponseEntity.ok(categoriaService.listar(nombre, estado, pageable));
    }

    @GetMapping("/exists")
    @PreAuthorize("hasAuthority('CATEGORIA_GESTIONAR')")
    public ResponseEntity<Map<String, Boolean>> exists(@RequestParam("nombre") String nombre,
                                                       @RequestParam(value = "excludeId", required = false) Long excludeId) {
        boolean exists = categoriaService.existeNombre(nombre, excludeId);
        return ResponseEntity.ok(Map.of("exists", exists));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CATEGORIA_GESTIONAR')")
    public ResponseEntity<CategoriaResponse> crear(@Validated @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(categoriaService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CATEGORIA_GESTIONAR')")
    public ResponseEntity<CategoriaResponse> actualizar(@PathVariable Long id,
                                                        @Validated @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(categoriaService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('CATEGORIA_GESTIONAR')")
    public ResponseEntity<CategoriaResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaService.toggleEstado(id));
    }
}
