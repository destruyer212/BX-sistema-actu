package com.factura.sistemafactura.service.pdf;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import java.util.Map;

@Service
public class PdfRenderService {

    private final TemplateEngine templateEngine;

    public PdfRenderService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public String renderHtml(String template, Map<String, Object> model) {
        Context context = new Context(Locale.getDefault());
        context.setVariables(model);
        return templateEngine.process(template, context);
    }

    public byte[] renderPdfFromHtml(String html) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.toStream(output);
            builder.useFastMode();
            builder.withHtmlContent(html, resolveBaseUri());
            registerOptionalFont(builder);
            builder.run();
            return output.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Error generando PDF", e);
        }
    }

    private String resolveBaseUri() throws IOException {
        URL url = new ClassPathResource("/").getURL();
        return url.toString();
    }

    private void registerOptionalFont(PdfRendererBuilder builder) {
        ClassPathResource fontResource = new ClassPathResource("fonts/DejaVuSans.ttf");
        if (fontResource.exists()) {
            builder.useFont(() -> {
                try {
                    return fontResource.getInputStream();
                } catch (IOException e) {
                    throw new IllegalStateException("No se pudo cargar la fuente", e);
                }
            }, "DejaVu Sans");
        }
    }
}
