package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import com.factura.sistemafactura.repository.facturacion.PedidoRepository;
import com.factura.sistemafactura.util.NumeroALetras;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;

@Service
public class PdfService {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Transactional(readOnly = true)
    public void generarPdf(Long pedidoId, HttpServletResponse response)
            throws DocumentException, IOException {

        NotaPedido pedido = pedidoRepository.findByIdConTodo(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "inline; filename=nota_pedido_" + pedido.getNumero() + ".pdf");

        Document document = new Document(PageSize.A4, 36, 36, 60, 60);
        PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());

        // Pie de página moderno
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter writer, Document document) {
                PdfPTable footer = new PdfPTable(1);
                try {
                    footer.setTotalWidth(523);
                    footer.setWidths(new int[]{1});
                    footer.setLockedWidth(true);
                    footer.getDefaultCell().setFixedHeight(25);
                    footer.getDefaultCell().setBorder(Rectangle.TOP);
                    footer.getDefaultCell().setHorizontalAlignment(Element.ALIGN_CENTER);
                    footer.addCell(new Phrase("© 2025 BX Empresa. Todos los derechos reservados", 
                            new Font(Font.FontFamily.HELVETICA, 9, Font.ITALIC, BaseColor.GRAY)));
                    footer.writeSelectedRows(0, -1, 36, 30, writer.getDirectContent());
                } catch (DocumentException de) {
                    de.printStackTrace();
                }
            }
        });

        document.open();

        DecimalFormat df = new DecimalFormat("#,##0.00");

        // Tipografías
        Font title = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, new BaseColor(0, 102, 204));
        Font subtitle = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.DARK_GRAY);
        Font bold = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
        Font normal = new Font(Font.FontFamily.HELVETICA, 10);
        Font tableHeader = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);

        // =========================
        // ENCABEZADO MODERNO
        // =========================
        PdfPTable header = new PdfPTable(2);
        header.setWidthPercentage(100);
        header.setWidths(new float[]{3, 1});
        header.setSpacingAfter(20);

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.addElement(new Paragraph("NOTA DE PEDIDO", title));
        left.addElement(new Paragraph("Número: " + valor(pedido.getNumero()), subtitle));
        left.addElement(new Paragraph("Fecha: " + valor(pedido.getFechaCreacion()), subtitle));

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        try {
            Image qr = generarQR("NOTA PEDIDO N° " + pedido.getNumero());
            qr.scaleAbsolute(100, 100);
            right.addElement(qr);
        } catch (Exception e) {
            e.printStackTrace();
        }

        header.addCell(left);
        header.addCell(right);
        document.add(header);

        // =========================
        // DATOS DEL CLIENTE
        // =========================
        PdfPTable clientTable = new PdfPTable(2);
        clientTable.setWidthPercentage(100);
        clientTable.setSpacingAfter(20);
        clientTable.setWidths(new float[]{1, 3});

        clientTable.addCell(infoCell("Cliente:", bold, BaseColor.LIGHT_GRAY));
        clientTable.addCell(infoCell(valor(pedido.getCliente() != null ? pedido.getCliente().getRazonSocial() : "-"), normal, BaseColor.WHITE));

        clientTable.addCell(infoCell("Dirección:", bold, BaseColor.LIGHT_GRAY));
        clientTable.addCell(infoCell(valor(pedido.getDireccion()), normal, BaseColor.WHITE));

        document.add(clientTable);

        // =========================
        // DETALLE PRODUCTOS (MODERNO)
        // =========================
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{4, 1, 2, 2});
        table.setSpacingBefore(10f);
        table.setSpacingAfter(10f);

        addHeader(table, "Producto", tableHeader);
        addHeader(table, "Cant.", tableHeader);
        addHeader(table, "Precio", tableHeader);
        addHeader(table, "Total", tableHeader);

        for (NotaPedidoDetalle d : pedido.getDetalles()) {
            table.addCell(cell(d.getProducto().getNombre(), normal));
            table.addCell(cell(d.getCantidad().toString(), normal));
            table.addCell(cell("S/ " + df.format(d.getPrecioUnitario()), normal));
            table.addCell(cell("S/ " + df.format(d.getTotal()), normal));
        }

        document.add(table);

        // =========================
        // TOTALES DESTACADOS
        // =========================
        PdfPTable totales = new PdfPTable(2);
        totales.setWidthPercentage(40);
        totales.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totales.setSpacingBefore(10f);

        totales.addCell(totalCell("Subtotal"));
        totales.addCell(totalCell("S/ " + df.format(nvl(pedido.getSubtotal())), true));

        totales.addCell(totalCell("IGV"));
        totales.addCell(totalCell("S/ " + df.format(nvl(pedido.getIgv())), true));

        totales.addCell(totalCell("TOTAL"));
        totales.addCell(totalCell("S/ " + df.format(nvl(pedido.getTotal())), true));

        document.add(totales);

        // =========================
        // TOTAL EN LETRAS
        // =========================
        document.add(Chunk.NEWLINE);
        Paragraph totalLetra = new Paragraph(
                "SON: " + NumeroALetras.convertir(nvl(pedido.getTotal())), bold);
        totalLetra.setAlignment(Element.ALIGN_LEFT);
        document.add(totalLetra);

        document.close();
    }

    // =========================
    // MÉTODOS AUXILIARES
    // =========================
    private BigDecimal nvl(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private String valor(Object v) {
        return v != null ? v.toString() : "-";
    }

    private PdfPCell infoCell(String text, Font font, BaseColor bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5);
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }

    private void addHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new BaseColor(0, 102, 204));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        return cell;
    }

    private PdfPCell totalCell(String text, boolean bold) {
        Font f = bold ? new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD) :
                        new Font(Font.FontFamily.HELVETICA, 10);
        PdfPCell cell = new PdfPCell(new Phrase(text, f));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell.setPadding(5);
        return cell;
    }

    private PdfPCell totalCell(String text) {
        return totalCell(text, false);
    }

    private Image generarQR(String texto) throws Exception {
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(texto, BarcodeFormat.QR_CODE, 200, 200);

        BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 200; y++) {
                image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
            }
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return Image.getInstance(baos.toByteArray());
    }
}
