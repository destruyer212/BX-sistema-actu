package com.factura.sistemafactura.controller.guia;

import com.factura.sistemafactura.dto.guias.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.guias.GuiaRemisionListadoResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionPartidaConfigResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionResponse;
import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.service.guias.GuiaRemisionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/guias-remision")
public class GuiaRemisionController {

    private final GuiaRemisionService guiaRemisionService;

    public GuiaRemisionController(GuiaRemisionService guiaRemisionService) {
        this.guiaRemisionService = guiaRemisionService;
    }

    @PostMapping
    public ResponseEntity<GuiaRemisionResponse> crear(@RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.crear(request));
    }

    @GetMapping("/config/partida")
    public ResponseEntity<GuiaRemisionPartidaConfigResponse> obtenerConfigPartida() {
        return ResponseEntity.ok(guiaRemisionService.obtenerConfigPartida());
    }

    @GetMapping
    public ResponseEntity<List<GuiaRemisionListadoResponse>> listar(@RequestParam(value = "estado", required = false) GuiaRemisionEstado estado) {
        return ResponseEntity.ok(guiaRemisionService.listar(estado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GuiaRemisionResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.obtener(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GuiaRemisionResponse> actualizar(@PathVariable Long id,
                                                           @RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.actualizar(id, request));
    }

    @PutMapping("/{id}/emitir")
    public ResponseEntity<GuiaRemisionResponse> emitir(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.emitir(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<GuiaRemisionResponse> eliminar(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.anular(id));
    }
}
