package com.factura.sistemafactura.controller.guia;

import com.factura.sistemafactura.dto.guias.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.guias.GuiaRemisionListadoResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionPartidaConfigResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionResponse;
import com.factura.sistemafactura.dto.sunat.GuiaRemisionSunatResponse;
import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.service.guias.GuiaRemisionService;
import com.factura.sistemafactura.service.sunat.GuiaRemisionSunatService;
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
    private final GuiaRemisionSunatService guiaRemisionSunatService;

    public GuiaRemisionController(GuiaRemisionService guiaRemisionService,
            GuiaRemisionSunatService guiaRemisionSunatService) {
        this.guiaRemisionService = guiaRemisionService;
        this.guiaRemisionSunatService = guiaRemisionSunatService;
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
    public ResponseEntity<List<GuiaRemisionListadoResponse>> listar(
            @RequestParam(value = "estado", required = false) GuiaRemisionEstado estado) {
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

    @PostMapping("/{id}/enviar-sunat")
    public ResponseEntity<?> enviarSunat(@PathVariable Long id,
                                         @RequestParam(value = "reenviar", defaultValue = "false") boolean reenviar) {
        try {
            GuiaRemisionSunatResponse resp = guiaRemisionSunatService.enviarSunat(id, reenviar);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(java.util.Map.of("message", ex.getMessage()));
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatus()).body(java.util.Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(java.util.Map.of("message", "Error enviando GRE a SUNAT"));
        }
    }

    @PostMapping("/{id}/consultar-ticket")
    public ResponseEntity<?> consultarTicket(@PathVariable Long id) {
        try {
            GuiaRemisionSunatResponse resp = guiaRemisionSunatService.consultarTicket(id);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(java.util.Map.of("message", ex.getMessage()));
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatus()).body(java.util.Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(java.util.Map.of("message", "Error consultando ticket GRE en SUNAT"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<GuiaRemisionResponse> eliminar(@PathVariable Long id) {
        return ResponseEntity.ok(guiaRemisionService.anular(id));
    }
}
