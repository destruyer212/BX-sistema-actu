package com.factura.sistemafactura.controller.facturacion;

import com.factura.sistemafactura.service.facturacion.PdfService;
import com.itextpdf.text.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    @Autowired
    private PdfService pdfService;

    // 🔥 ÚNICO ENDPOINT PARA PDF
    @GetMapping("/generar-pdf/{pedidoId}")
    public void generarPdf(
            @PathVariable Long pedidoId,
            HttpServletResponse response
    ) throws DocumentException, IOException {

        // 👉 NO pongas lógica aquí
        // 👉 SOLO delega al servicio
        pdfService.generarPdf(pedidoId, response);
    }
}

