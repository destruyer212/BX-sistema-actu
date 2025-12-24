package com.factura.sistemafactura.controller.guia;

import com.factura.sistemafactura.dto.guias.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.guias.GuiaRemisionPartidaConfigResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionResponse;
import com.factura.sistemafactura.service.guias.GuiaRemisionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GuiaRemisionLegacyController {

    private final GuiaRemisionService guiaRemisionService;

    public GuiaRemisionLegacyController(GuiaRemisionService guiaRemisionService) {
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

    @GetMapping("/guia-remision/config/partida")
    public ResponseEntity<GuiaRemisionPartidaConfigResponse> obtenerConfigPartida() {
        return ResponseEntity.ok(guiaRemisionService.obtenerConfigPartida());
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
