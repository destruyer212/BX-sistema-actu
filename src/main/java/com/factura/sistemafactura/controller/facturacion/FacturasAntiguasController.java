package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaCabeceraDTO;
import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaViewDTO;
import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.service.facturacion.FacturasAntiguasService;
import com.factura.sistemafactura.service.pdf.PdfRenderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/facturasantiguas")
public class FacturasAntiguasController {

    private static final String PDF_TEMPLATE = "pdf/factura_antigua";

    private final FacturasAntiguasService facturasAntiguasService;
    private final PdfRenderService pdfRenderService;

    public FacturasAntiguasController(FacturasAntiguasService facturasAntiguasService,
                                      PdfRenderService pdfRenderService) {
        this.facturasAntiguasService = facturasAntiguasService;
        this.pdfRenderService = pdfRenderService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "0") Integer page,
                         @RequestParam(defaultValue = "20") Integer size,
                         Model model) {
        int safePage = page != null && page >= 0 ? page : 0;
        int safeSize = size != null && size > 0 ? Math.min(size, 100) : 20;
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<FacturaAntiguaCabeceraDTO> result = facturasAntiguasService.listar(q, pageable);
        model.addAttribute("page", result);
        model.addAttribute("q", q != null ? q.trim() : "");
        model.addAttribute("size", safeSize);
        return "facturasantiguas/list";
    }

    @GetMapping("/{comprobanteId}")
    public String verDetalle(@PathVariable Integer comprobanteId, Model model) {
        FacturaAntiguaViewDTO factura = facturasAntiguasService.obtenerFactura(comprobanteId);
        model.addAttribute("factura", factura);
        model.addAttribute("esCredito", facturasAntiguasService.isCredito(factura.getCabecera().getTipoPago()));
        return "facturasantiguas/detalle";
    }

    @GetMapping("/{comprobanteId}/pdf")
    public ResponseEntity<byte[]> descargarPdf(@PathVariable Integer comprobanteId) {
        FacturaAntiguaViewDTO factura = facturasAntiguasService.obtenerFactura(comprobanteId);
        DocumentPdfDTO document = facturasAntiguasService.buildPdfDocument(factura);
        Map<String, Object> model = new HashMap<>();
        model.put("document", document);
        model.put("cabecera", factura.getCabecera());
        model.put("esCredito", facturasAntiguasService.isCredito(factura.getCabecera().getTipoPago()));
        String html = pdfRenderService.renderHtml(PDF_TEMPLATE, model);
        byte[] pdf = pdfRenderService.renderPdfFromHtml(html);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(buildFilename(document, comprobanteId))
                .build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }

    private String buildFilename(DocumentPdfDTO document, Integer comprobanteId) {
        String numero = document != null && document.getDocumento() != null
                ? document.getDocumento().getNumero()
                : null;
        String base = numero != null && !numero.trim().isEmpty() ? numero : String.valueOf(comprobanteId);
        String sanitized = base.replaceAll("[^a-zA-Z0-9_-]", "_");
        return "FACTURA-ANTIGUA-" + sanitized + ".pdf";
    }
}
