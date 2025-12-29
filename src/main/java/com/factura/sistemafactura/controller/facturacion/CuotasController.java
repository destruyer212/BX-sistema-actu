package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.deudas.ActualizarCodigoPagoBancoRequest;
import com.factura.sistemafactura.dto.facturacion.deudas.ActualizarOrigenDeudaRequest;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaDetalleResponse;
import com.factura.sistemafactura.service.facturacion.DeudasService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cuotas")
public class CuotasController {

    private final DeudasService deudasService;

    public CuotasController(DeudasService deudasService) {
        this.deudasService = deudasService;
    }

    @GetMapping("/{cuotaId}/detalle")
    public ResponseEntity<ComprobanteCuotaDetalleResponse> obtenerDetalle(@PathVariable Long cuotaId) {
        return ResponseEntity.ok(deudasService.obtenerDetalleCuota(cuotaId));
    }

    @PutMapping("/{cuotaId}/codigo-banco")
    public ResponseEntity<ComprobanteCuotaDetalleResponse> actualizarCodigoBanco(@PathVariable Long cuotaId,
                                                                                 @RequestBody ActualizarCodigoPagoBancoRequest request) {
        return ResponseEntity.ok(deudasService.actualizarCodigoPagoBancoDetalle(cuotaId, request));
    }

    @PutMapping("/{cuotaId}/origen-deuda")
    public ResponseEntity<ComprobanteCuotaDetalleResponse> actualizarOrigenDeuda(@PathVariable Long cuotaId,
                                                                                 @RequestBody ActualizarOrigenDeudaRequest request) {
        return ResponseEntity.ok(deudasService.actualizarOrigenDeuda(cuotaId, request));
    }
}
