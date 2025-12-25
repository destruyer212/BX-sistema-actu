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

    private static final float FOOTER_PADDING = 12f;
    private static final float FOOTER_GAP = 6f;
    private static final float SON_HEIGHT = 26f;
    private static final float QR_SIZE = 80f;
    private static final float HASH_HEIGHT = 18f;
    private static final float QR_BLOCK_HEIGHT = QR_SIZE + HASH_HEIGHT;
    private static final float LEGAL_HEIGHT = 28f;
    private static final float FOOTER_HEIGHT = SON_HEIGHT + QR_BLOCK_HEIGHT + LEGAL_HEIGHT + (FOOTER_GAP * 2);
    private static final float TOTALS_BLOCK_HEIGHT = 48f;
    private static final float QR_BLOCK_WIDTH = 120f;
    private static final String LEGAL_TEXT = "Autorizado para ser emisor electrónico mediante la Resolucion Superintendencia N. "
            + "155-2017/SUNAT. Representación impresa del Comprobante de Pago Electrónico. Consulte y/o descargue "
            + "su comprobante electrónico en Sunat.gob.pe";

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

        float footerMargin = FOOTER_HEIGHT + FOOTER_PADDING;
        Document document = new Document(PageSize.A4, 36, 36, 60, footerMargin);
        PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());

        document.open();

        DecimalFormat df = new DecimalFormat("#,##0.00");

        // Tipografías
        Font title = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, new BaseColor(0, 102, 204));
        Font subtitle = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.DARK_GRAY);
        Font bold = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
        Font normal = new Font(Font.FontFamily.HELVETICA, 10);
        Font tableHeader = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);
        Font footerBold = new Font(Font.FontFamily.HELVETICA, 9, Font.BOLD);
        Font footerSmall = new Font(Font.FontFamily.HELVETICA, 7);
        Font legalFont = new Font(Font.FontFamily.HELVETICA, 6);

        Image qrCandidate = null;
        try {
            qrCandidate = generarQR("NOTA PEDIDO N° " + pedido.getNumero());
            qrCandidate.scaleAbsolute(QR_SIZE, QR_SIZE);
        } catch (Exception e) {
            e.printStackTrace();
        }
        final Image footerQr = qrCandidate;
        final String hashText = buildHashText(pedido);

        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter writer, Document document) {
                drawFooter(writer, document, pedido, footerQr, hashText, footerBold, footerSmall, legalFont);
            }
        });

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

        ensureSpaceForFooter(document, writer, TOTALS_BLOCK_HEIGHT + FOOTER_GAP);
        document.add(totales);

        document.close();
    }

    // =========================
    // MÉTODOS AUXILIARES
    // =========================
    private void ensureSpaceForFooter(Document document, PdfWriter writer, float requiredHeight) {
        float footerStartY = document.getPageSize().getBottom() + FOOTER_PADDING;
        float footerTopY = footerStartY + FOOTER_HEIGHT;
        float currentY = writer.getVerticalPosition(true);
        if (currentY - requiredHeight < footerTopY) {
            document.newPage();
        }
    }

    private void drawFooter(PdfWriter writer,
                            Document document,
                            NotaPedido pedido,
                            Image qrImage,
                            String hashText,
                            Font sonFont,
                            Font hashFont,
                            Font legalFont) {
        float leftX = document.leftMargin();
        float rightX = document.getPageSize().getRight() - document.rightMargin();
        float contentWidth = rightX - leftX;

        float footerStartY = document.getPageSize().getBottom() + FOOTER_PADDING;
        float footerTopY = footerStartY + FOOTER_HEIGHT;
        float sonTopY = footerTopY;
        float qrTopY = sonTopY - SON_HEIGHT - FOOTER_GAP;
        float legalTopY = qrTopY - QR_BLOCK_HEIGHT - FOOTER_GAP;

        PdfPTable sonTable = buildSonTable(pedido, sonFont, contentWidth);
        sonTable.writeSelectedRows(0, -1, leftX, sonTopY, writer.getDirectContent());

        PdfPTable qrTable = buildQrBlock(qrImage, hashText, hashFont);
        qrTable.writeSelectedRows(0, -1, leftX, qrTopY, writer.getDirectContent());

        drawLegalText(writer, leftX, legalTopY, contentWidth, legalFont);
    }

    private PdfPTable buildSonTable(NotaPedido pedido, Font font, float contentWidth) {
        PdfPTable table = new PdfPTable(1);
        table.setTotalWidth(contentWidth);
        table.setLockedWidth(true);
        PdfPCell cell = new PdfPCell(new Phrase("SON: " + NumeroALetras.convertir(nvl(pedido.getTotal())), font));
        cell.setBorder(Rectangle.BOX);
        cell.setFixedHeight(SON_HEIGHT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPaddingLeft(6f);
        cell.setPaddingRight(6f);
        table.addCell(cell);
        return table;
    }

    private PdfPTable buildQrBlock(Image qrImage, String hashText, Font hashFont) {
        PdfPTable table = new PdfPTable(1);
        table.setTotalWidth(QR_BLOCK_WIDTH);
        table.setLockedWidth(true);

        PdfPCell qrCell = new PdfPCell();
        qrCell.setBorder(Rectangle.NO_BORDER);
        qrCell.setFixedHeight(QR_SIZE);
        qrCell.setHorizontalAlignment(Element.ALIGN_LEFT);
        if (qrImage != null) {
            qrCell.addElement(qrImage);
        } else {
            qrCell.addElement(new Phrase("QR", hashFont));
        }
        table.addCell(qrCell);

        String safeHash = hashText != null && !hashText.isBlank() ? hashText : "-";
        PdfPCell hashCell = new PdfPCell(new Phrase("Hash: " + safeHash, hashFont));
        hashCell.setBorder(Rectangle.NO_BORDER);
        hashCell.setFixedHeight(HASH_HEIGHT);
        hashCell.setVerticalAlignment(Element.ALIGN_TOP);
        table.addCell(hashCell);

        return table;
    }

    private void drawLegalText(PdfWriter writer, float leftX, float topY, float contentWidth, Font legalFont) {
        ColumnText ct = new ColumnText(writer.getDirectContent());
        Phrase legal = new Phrase(LEGAL_TEXT, legalFont);
        ct.setSimpleColumn(legal, leftX, topY - LEGAL_HEIGHT, leftX + contentWidth, topY, 8, Element.ALIGN_CENTER);
        try {
            ct.go();
        } catch (DocumentException e) {
            e.printStackTrace();
        }
    }

    private String buildHashText(NotaPedido pedido) {
        if (pedido == null || pedido.getNumero() == null) {
            return "-";
        }
        return pedido.getNumero();
    }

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
