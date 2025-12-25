package com.factura.sistemafactura.controller.pdf;

import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.service.pdf.DocumentDataService;
import com.factura.sistemafactura.service.pdf.PdfRenderService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/pdf")
public class PdfController {

    private final DocumentDataService documentDataService;
    private final PdfRenderService pdfRenderService;

    public PdfController(DocumentDataService documentDataService, PdfRenderService pdfRenderService) {
        this.documentDataService = documentDataService;
        this.pdfRenderService = pdfRenderService;
    }

    @GetMapping("/{tipo}/{id}")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable String tipo, @PathVariable Long id) {
        PdfDocumentType documentType;
        try {
            documentType = PdfDocumentType.from(tipo);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
        DocumentPdfDTO data;
        String template;
        switch (documentType) {
            case FACTURA:
                data = documentDataService.getFacturaData(id);
                template = "pdf/factura";
                break;
            case BOLETA:
                data = documentDataService.getBoletaData(id);
                template = "pdf/boleta";
                break;
            case NOTA_PEDIDO:
                data = documentDataService.getNotaPedidoData(id);
                template = "pdf/nota_pedido";
                break;
            default:
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo no soportado");
        }

        try {
            Map<String, Object> model = new HashMap<>();
            model.put("document", data);
            String html = pdfRenderService.renderHtml(template, model);
            byte[] pdf = pdfRenderService.renderPdfFromHtml(html);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename(buildFilename(documentType, data))
                    .build());
            return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    private String buildFilename(PdfDocumentType tipo, DocumentPdfDTO data) {
        String numero = data != null && data.getDocumento() != null ? data.getDocumento().getNumero() : "documento";
        String sanitized = numero.replaceAll("[^a-zA-Z0-9_-]", "_");
        return tipo.name() + "-" + sanitized + ".pdf";
    }
}
