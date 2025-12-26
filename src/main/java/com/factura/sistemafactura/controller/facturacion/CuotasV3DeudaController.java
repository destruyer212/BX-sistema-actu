package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResumenResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.GenerarDeudaRequest;
import com.factura.sistemafactura.service.facturacion.DeudasService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cuotasv3")
public class CuotasV3DeudaController {

    private final DeudasService deudasService;

    public CuotasV3DeudaController(DeudasService deudasService) {
        this.deudasService = deudasService;
    }

    @PostMapping("/comprobantes/{comprobanteId}/generar-deuda")
    public ResponseEntity<ComprobanteCuotasResponse> generarDeuda(@PathVariable Long comprobanteId,
                                                                  @RequestBody GenerarDeudaRequest request) {
        return ResponseEntity.ok(deudasService.generarDeuda(comprobanteId, request));
    }

    @GetMapping("/comprobantes/{comprobanteId}/resumen")
    public ResponseEntity<ComprobanteDeudaResumenResponse> obtenerResumen(@PathVariable Long comprobanteId) {
        return ResponseEntity.ok(deudasService.obtenerResumenDeuda(comprobanteId));
    }
}
