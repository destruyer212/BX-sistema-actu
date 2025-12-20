package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.NotaPedidoRequest;
import com.factura.sistemafactura.dto.NotaPedidoResponse;
import com.factura.sistemafactura.dto.NumeroDocumento;
import com.factura.sistemafactura.service.NotaPedidoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/nota-pedido")
public class NotaPedidoController {

    private final NotaPedidoService notaPedidoService;
    private static final Logger log = LoggerFactory.getLogger(NotaPedidoController.class);

    public NotaPedidoController(NotaPedidoService notaPedidoService) {
        this.notaPedidoService = notaPedidoService;
    }

    @GetMapping("/next-number")
    public ResponseEntity<NumeroDocumento> siguienteNumero() {
        try {
            return ResponseEntity.ok(notaPedidoService.siguienteNumero());
        } catch (Exception ex) {
            log.error("Error obteniendo siguiente número de nota de pedido", ex);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> crear(@Validated @RequestBody NotaPedidoRequest request) {
        try {
            return ResponseEntity.ok(notaPedidoService.crear(request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", ex.getMessage(),
                    "fieldErrors", java.util.List.of()
            ));
        }
    }

    @PostMapping("/{id}/aprobar")
    public ResponseEntity<NotaPedidoResponse> aprobar(@PathVariable Long id) {
        return ResponseEntity.ok(notaPedidoService.aprobar(id));
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<NotaPedidoResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(notaPedidoService.cancelar(id));
    }
}
