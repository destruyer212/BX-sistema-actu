package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.GuiaRemisionListadoResponse;
import com.factura.sistemafactura.dto.GuiaRemisionPartidaConfigResponse;
import com.factura.sistemafactura.dto.GuiaRemisionResponse;
import com.factura.sistemafactura.entity.GuiaRemisionEstado;
import com.factura.sistemafactura.service.GuiaRemisionService;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api")
public class GuiaRemisionController {

    private final GuiaRemisionService guiaRemisionService;

    public GuiaRemisionController(GuiaRemisionService guiaRemisionService) {
        this.guiaRemisionService = guiaRemisionService;
    }

    @PostMapping("/nota-pedido/{id}/guia-remision")
    public ResponseEntity<GuiaRemisionResponse> crearDesdeNotaPedido(@PathVariable Long id,
                                                                     @RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.crearDesdeNotaPedido(id, request));
    }

    @PostMapping("/comprobante-venta/{id}/guia-remision")
    public ResponseEntity<GuiaRemisionResponse> crearDesdeComprobante(@PathVariable Long id,
                                                                      @RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.crearDesdeComprobante(id, request));
    }

    @PostMapping("/guia-remision")
    public ResponseEntity<GuiaRemisionResponse> crear(@RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.crear(request));
    }

    @PostMapping("/guias-remision")
    public ResponseEntity<GuiaRemisionResponse> crearAlias(@RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.crear(request));
    }

    @GetMapping("/guia-remision/config/partida")
    public ResponseEntity<GuiaRemisionPartidaConfigResponse> obtenerConfigPartida() {
        return ResponseEntity.ok(guiaRemisionService.obtenerConfigPartida());
    }

    @GetMapping("/guias-remision")
    public ResponseEntity<List<GuiaRemisionListadoResponse>> listar(@RequestParam(value = "estado", required = false) GuiaRemisionEstado estado) {
        return ResponseEntity.ok(guiaRemisionService.listar(estado));
    }

    @GetMapping("/guias-remision/{id}")
    public ResponseEntity<GuiaRemisionResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.obtener(id));
    }

    @PutMapping("/guias-remision/{id}")
    public ResponseEntity<GuiaRemisionResponse> actualizar(@PathVariable Long id,
                                                           @RequestBody GuiaRemisionCreateRequest request) {
        return ResponseEntity.ok(guiaRemisionService.actualizar(id, request));
    }

    @GetMapping("/guia-remision/{id:[0-9]+}")
    public ResponseEntity<GuiaRemisionResponse> obtenerAlias(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.obtener(id));
    }

    @PostMapping("/guias-remision/{id}/emitir")
    public ResponseEntity<GuiaRemisionResponse> emitir(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.emitir(id));
    }

    @PostMapping("/guias-remision/{id}/anular")
    public ResponseEntity<GuiaRemisionResponse> anular(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.anular(id));
    }
}
