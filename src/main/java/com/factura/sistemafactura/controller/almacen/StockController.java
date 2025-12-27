package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.stock.StockSimpleResponse;
import com.factura.sistemafactura.dto.almacen.stock.StockTrasladoRequest;
import com.factura.sistemafactura.dto.almacen.stock.StockTrasladoResponse;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.service.almacen.StockTransferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockAlmacenRepository stockAlmacenRepository;
    private final StockTransferService stockTransferService;
    private static final Logger log = LoggerFactory.getLogger(StockController.class);

    public StockController(StockAlmacenRepository stockAlmacenRepository, StockTransferService stockTransferService) {
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.stockTransferService = stockTransferService;
    }

    @GetMapping
    public ResponseEntity<StockSimpleResponse> obtener(@RequestParam Long productoId, @RequestParam Long almacenId) {
        Integer stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(productoId, almacenId)
                .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                .orElse(0);
        return ResponseEntity.ok(new StockSimpleResponse(productoId, almacenId, stock));
    }

    @PostMapping("/traslado")
    public ResponseEntity<?> trasladar(@Validated @RequestBody StockTrasladoRequest request) {
        return procesarTraslado(request, "/api/stock/traslado");
    }

    @PostMapping("/traslados")
    public ResponseEntity<?> trasladarBatch(@Validated @RequestBody StockTrasladoRequest request) {
        return procesarTraslado(request, "/api/stock/traslados");
    }

    private ResponseEntity<?> procesarTraslado(StockTrasladoRequest request, String endpoint) {
        try {
            log.info("POST {} payload: {}", endpoint, request);
            Long usuarioId = stockTransferService.obtenerUsuarioActualId();
            if (usuarioId != null) {
                log.info("Usuario traslado: {}", usuarioId);
            }
            return ResponseEntity.ok(stockTransferService.trasladar(request));
        } catch (IllegalArgumentException ex) {
            log.warn("Validación traslado falló: {}", ex.getMessage());
            return ResponseEntity.badRequest().body(ex.getMessage());
        } catch (Exception ex) {
            log.error("Error en traslado de stock", ex);
            return ResponseEntity.status(500).body("Error interno al trasladar stock");
        }
    }
}
