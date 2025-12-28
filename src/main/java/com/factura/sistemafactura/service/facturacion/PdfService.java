package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.service.pdf.DocumentDataService;
import com.factura.sistemafactura.service.pdf.PdfRenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@Service
public class PdfService {

    private static final Logger log = LoggerFactory.getLogger(PdfService.class);
    private static final String NOTA_PEDIDO_TEMPLATE = "pdf/nota_pedido";

    private final DocumentDataService documentDataService;
    private final PdfRenderService pdfRenderService;
    private final Environment environment;

    public PdfService(DocumentDataService documentDataService,
                      PdfRenderService pdfRenderService,
                      Environment environment) {
        this.documentDataService = documentDataService;
        this.pdfRenderService = pdfRenderService;
        this.environment = environment;
    }

    @Transactional(readOnly = true)
    public void generarPdf(Long pedidoId, HttpServletResponse response) throws IOException {
        DocumentPdfDTO data = documentDataService.getNotaPedidoData(pedidoId);
        if (isDevProfile()) {
            log.info("[PDF_NOTA_PEDIDO] Generando PDF NotaPedido con template={} id={}",
                    NOTA_PEDIDO_TEMPLATE, pedidoId);
        }
        Map<String, Object> model = new HashMap<>();
        model.put("document", data);
        String html = pdfRenderService.renderHtml(NOTA_PEDIDO_TEMPLATE, model);
        byte[] pdf = pdfRenderService.renderPdfFromHtml(html);

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=\"" + buildFilename(data, pedidoId) + "\"");
        response.getOutputStream().write(pdf);
        response.flushBuffer();
    }

    private String buildFilename(DocumentPdfDTO data, Long pedidoId) {
        DocumentPdfDTO.DocumentoDTO doc = data != null ? data.getDocumento() : null;
        String serie = doc != null ? doc.getSerie() : null;
        String correlativo = doc != null ? doc.getCorrelativo() : null;
        String base = buildNotaPedidoBase(serie, correlativo, doc != null ? doc.getNumero() : null);
        if (base == null) {
            return "NOTAPEDIDO.pdf";
        }
        return "NOTAPEDIDO-" + base + ".pdf";
    }

    private String buildNotaPedidoBase(String serie, String correlativo, String numero) {
        if (serie != null && !serie.isBlank() && correlativo != null && !correlativo.isBlank()
                && !"-".equals(serie.trim()) && !"-".equals(correlativo.trim())) {
            return serie.trim() + "-" + correlativo.trim();
        }
        if (numero == null) {
            return null;
        }
        String cleaned = numero.trim().replaceAll("\\s+", "");
        if (cleaned.isEmpty() || "-".equals(cleaned)) {
            return null;
        }
        return cleaned;
    }

    private boolean isDevProfile() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "dev".equalsIgnoreCase(profile));
    }
}
