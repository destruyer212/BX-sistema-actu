package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ClienteDeudaResponse;
import com.factura.sistemafactura.dto.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.ComprobanteDeudaResponse;
import com.factura.sistemafactura.dto.ComprobantePagoResponse;
import com.factura.sistemafactura.dto.RegistrarPagoRequest;
import com.factura.sistemafactura.dto.RegistrarPagoResponse;
import com.factura.sistemafactura.service.DeudasService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/deudas")
public class DeudasController {

    private final DeudasService deudasService;

    public DeudasController(DeudasService deudasService) {
        this.deudasService = deudasService;
    }

    @GetMapping("/clientes")
    public ResponseEntity<List<ClienteDeudaResponse>> listarClientes() {
        return ResponseEntity.ok(deudasService.listarClientesConDeuda());
    }

    @GetMapping("/clientes/{clienteId}/comprobantes")
    public ResponseEntity<List<ComprobanteDeudaResponse>> listarComprobantes(@PathVariable Long clienteId) {
        return ResponseEntity.ok(deudasService.listarComprobantesCliente(clienteId));
    }

    @GetMapping("/comprobantes/{comprobanteId}/cuotas")
    public ResponseEntity<ComprobanteCuotasResponse> obtenerCuotas(@PathVariable Long comprobanteId) {
        return ResponseEntity.ok(deudasService.obtenerCuotasComprobante(comprobanteId));
    }

    @GetMapping("/comprobantes/{comprobanteId}/pagos")
    public ResponseEntity<List<ComprobantePagoResponse>> listarPagos(@PathVariable Long comprobanteId) {
        return ResponseEntity.ok(deudasService.listarPagosComprobante(comprobanteId));
    }

    @PostMapping("/pagos")
    public ResponseEntity<RegistrarPagoResponse> registrarPago(@RequestBody RegistrarPagoRequest request) {
        return ResponseEntity.ok(deudasService.registrarPago(request));
    }
}
