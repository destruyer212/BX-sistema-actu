package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.deudas.ActualizarCodigoPagoBancoRequest;
import com.factura.sistemafactura.dto.facturacion.deudas.ClienteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.CodigoPagoBancoReporteResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaItemResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.GenerarDeudaRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.ComprobantePagoResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoEvidenciaPresignResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoResponse;
import com.factura.sistemafactura.service.facturacion.DeudasService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    @PutMapping("/cuotas/{cuotaId}/codigo-banco")
    public ResponseEntity<ComprobanteCuotaItemResponse> actualizarCodigoBanco(@PathVariable Long cuotaId,
                                                                              @RequestBody ActualizarCodigoPagoBancoRequest request) {
        return ResponseEntity.ok(deudasService.actualizarCodigoPagoBanco(cuotaId, request));
    }

    @GetMapping("/cuotas/reporte-codigo-banco")
    public ResponseEntity<CodigoPagoBancoReporteResponse> obtenerReporteCodigoBanco() {
        return ResponseEntity.ok(deudasService.obtenerReporteCodigoPagoBanco());
    }

    @PostMapping("/comprobantes/{comprobanteId}/generar")
    public ResponseEntity<ComprobanteCuotasResponse> generarDeuda(@PathVariable Long comprobanteId,
                                                                  @RequestBody GenerarDeudaRequest request) {
        return ResponseEntity.ok(deudasService.generarDeuda(comprobanteId, request));
    }

    @GetMapping("/comprobantes/{comprobanteId}/pagos")
    public ResponseEntity<List<ComprobantePagoResponse>> listarPagos(@PathVariable Long comprobanteId) {
        return ResponseEntity.ok(deudasService.listarPagosComprobante(comprobanteId));
    }

    @GetMapping("/pagos/{pagoId}/evidencias/{indice}/presign")
    public ResponseEntity<PagoEvidenciaPresignResponse> obtenerEvidenciaPresign(@PathVariable Long pagoId,
                                                                                @PathVariable Integer indice) {
        return ResponseEntity.ok(deudasService.obtenerEvidenciaPagoPresign(pagoId, indice));
    }

    @PostMapping("/pagos")
    public ResponseEntity<RegistrarPagoResponse> registrarPago(@RequestBody RegistrarPagoRequest request) {
        return ResponseEntity.ok(deudasService.registrarPago(request));
    }
}
