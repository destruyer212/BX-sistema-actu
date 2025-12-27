package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.catalogos.MarcaRequest;
import com.factura.sistemafactura.dto.catalogos.MarcaResponse;
import com.factura.sistemafactura.service.catalogos.MarcaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/marcas")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MARCA_VER')")
    public ResponseEntity<Page<MarcaResponse>> listar(@RequestParam(value = "nombre", required = false) String nombre,
                                                      @RequestParam(value = "estado", required = false) String estado,
                                                      Pageable pageable) {
        return ResponseEntity.ok(marcaService.listar(nombre, estado, pageable));
    }

    @GetMapping("/existe")
    @PreAuthorize("hasAuthority('MARCA_GESTIONAR')")
    public ResponseEntity<Map<String, Boolean>> existe(@RequestParam("nombre") String nombre,
                                                       @RequestParam(value = "excluirId", required = false) Long excluirId) {
        boolean existe = marcaService.existeNombre(nombre, excluirId);
        Map<String, Boolean> body = new HashMap<>();
        body.put("existe", existe);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MARCA_GESTIONAR')")
    public ResponseEntity<MarcaResponse> crear(@Validated @RequestBody MarcaRequest request) {
        return ResponseEntity.ok(marcaService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MARCA_GESTIONAR')")
    public ResponseEntity<MarcaResponse> actualizar(@PathVariable Long id,
                                                    @Validated @RequestBody MarcaRequest request) {
        return ResponseEntity.ok(marcaService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('MARCA_GESTIONAR')")
    public ResponseEntity<MarcaResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(marcaService.toggleEstado(id));
    }
}
