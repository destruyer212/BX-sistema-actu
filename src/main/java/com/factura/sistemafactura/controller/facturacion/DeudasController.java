package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.deudas.ActualizarCodigoPagoBancoRequest;
import com.factura.sistemafactura.dto.facturacion.deudas.ClienteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.CodigoPagoBancoReporteResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaItemResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteCuotasResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.ComprobanteDeudaResumenResponse;
import com.factura.sistemafactura.dto.facturacion.deudas.GenerarDeudaRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.ActualizarPagoRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.ComprobantePagoResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.PagoEvidenciaPresignResponse;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoRequest;
import com.factura.sistemafactura.dto.facturacion.pagos.RegistrarPagoResponse;
import com.factura.sistemafactura.service.facturacion.DeudasService;
import com.factura.sistemafactura.service.pdf.PdfRenderService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/deudas")
public class DeudasController {

    private final DeudasService deudasService;
    private final PdfRenderService pdfRenderService;

    public DeudasController(DeudasService deudasService, PdfRenderService pdfRenderService) {
        this.deudasService = deudasService;
        this.pdfRenderService = pdfRenderService;
    }

    @GetMapping("/clientes")
    public ResponseEntity<List<ClienteDeudaResponse>> listarClientes() {
        return ResponseEntity.ok(deudasService.listarClientesConDeuda());
    }

    @GetMapping("/vendedores/{vendedorId}/clientes")
    public ResponseEntity<List<ClienteDeudaResponse>> listarClientesPorVendedor(@PathVariable Long vendedorId) {
        return ResponseEntity.ok(deudasService.listarClientesConDeudaPorVendedor(vendedorId));
    }

    @GetMapping("/clientes/{clienteId}/comprobantes")
    public ResponseEntity<List<ComprobanteDeudaResponse>> listarComprobantes(@PathVariable Long clienteId) {
        return ResponseEntity.ok(deudasService.listarComprobantesCliente(clienteId));
    }

    @GetMapping("/vendedores/{vendedorId}/clientes/{clienteId}/comprobantes")
    public ResponseEntity<List<ComprobanteDeudaResponse>> listarComprobantesPorVendedor(@PathVariable Long vendedorId,
                                                                                        @PathVariable Long clienteId) {
        return ResponseEntity.ok(deudasService.listarComprobantesClientePorVendedor(vendedorId, clienteId));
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

    @PostMapping("/cuotas/{cuotaId}/confirmar-letra")
    public ResponseEntity<ComprobanteCuotaItemResponse> confirmarLetra(@PathVariable Long cuotaId) {
        return ResponseEntity.ok(deudasService.confirmarLetraCuota(cuotaId));
    }

    @PostMapping("/comprobantes/{comprobanteId}/generar")
    public ResponseEntity<ComprobanteCuotasResponse> generarDeuda(@PathVariable Long comprobanteId,
                                                                  @RequestBody GenerarDeudaRequest request) {
        return ResponseEntity.ok(deudasService.generarDeuda(comprobanteId, request));
    }

    @DeleteMapping("/comprobantes/{comprobanteId}")
    public ResponseEntity<Void> eliminarDeuda(@PathVariable Long comprobanteId) {
        deudasService.eliminarDeudaComprobante(comprobanteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/comprobantes/{comprobanteId}/pagos")
    public ResponseEntity<List<ComprobantePagoResponse>> listarPagos(@PathVariable Long comprobanteId) {
        return ResponseEntity.ok(deudasService.listarPagosComprobante(comprobanteId));
    }

    @GetMapping("/cuotas/{cuotaId}/pdf-letras")
    public ResponseEntity<byte[]> descargarPdfLetras(@PathVariable Long cuotaId) {
        ComprobanteCuotaDetalleResponse detalle = deudasService.obtenerDetalleCuota(cuotaId);
        if (detalle.getOrigenDeuda() == null
                || !"LETRAS".equalsIgnoreCase(detalle.getOrigenDeuda())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "PDF solo disponible para deudas con letras");
        }
        Long comprobanteId = detalle.getComprobanteId();
        ComprobanteDeudaResumenResponse resumen = comprobanteId != null
                ? deudasService.obtenerResumenDeuda(comprobanteId)
                : null;
        Map<String, Object> model = new HashMap<>();
        model.put("titulo", "FACTURA CREDITO");
        model.put("resumen", resumen);
        model.put("detalle", detalle);
        String html = pdfRenderService.renderHtml("pdf/factura_credito", model);
        byte[] pdf = pdfRenderService.renderPdfFromHtml(html);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(buildNombrePdf(resumen, detalle, cuotaId))
                .build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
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

    @PutMapping("/pagos/{pagoId}")
    public ResponseEntity<ComprobantePagoResponse> actualizarPago(@PathVariable Long pagoId,
                                                                  @RequestBody ActualizarPagoRequest request) {
        return ResponseEntity.ok(deudasService.actualizarPago(pagoId, request));
    }

    private String buildNombrePdf(ComprobanteDeudaResumenResponse resumen,
                                  ComprobanteCuotaDetalleResponse detalle,
                                  Long cuotaId) {
        String numero = resumen != null ? resumen.getNumero() : null;
        Long comprobanteId = detalle != null ? detalle.getComprobanteId() : null;
        String base = (numero == null || numero.isBlank())
                ? (comprobanteId != null ? "COMPROBANTE-" + comprobanteId : "COMPROBANTE")
                : numero;
        String cuotaParte = detalle != null && detalle.getNroCuota() != null
                ? "CUOTA-" + detalle.getNroCuota()
                : (cuotaId != null ? "CUOTA-" + cuotaId : "CUOTA");
        String sanitized = (base + "-" + cuotaParte).replaceAll("[^a-zA-Z0-9_-]", "_");
        return "FACTURA-CREDITO-" + sanitized + ".pdf";
    }
}
