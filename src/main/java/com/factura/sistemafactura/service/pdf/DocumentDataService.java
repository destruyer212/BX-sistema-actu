package com.factura.sistemafactura.service.pdf;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.facturacion.NotaPedidoDetalle;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.util.NumeroALetras;
import com.factura.sistemafactura.util.IgvCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class DocumentDataService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentDataService.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final BigDecimal TRACE_UNIT_100 = new BigDecimal("100.00");
    private static final String LEGAL_TEXT = "Autorizado para ser emisor electrónico mediante la Resolucion "
            + "Superintendencia N. 155-2017/SUNAT. Representación impresa del Comprobante de Pago Electrónico. "
            + "Consulte y/o descargue su comprobante electrónico en Sunat.gob.pe";

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final NotaPedidoRepository notaPedidoRepository;
    private final EmisorProperties emisorProperties;
    private final QrService qrService;
    private final DecimalFormat amountFormat;

    public DocumentDataService(ComprobanteVentaRepository comprobanteVentaRepository,
                               NotaPedidoRepository notaPedidoRepository,
                               EmisorProperties emisorProperties,
                               QrService qrService) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.notaPedidoRepository = notaPedidoRepository;
        this.emisorProperties = emisorProperties;
        this.qrService = qrService;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setDecimalSeparator('.');
        this.amountFormat = new DecimalFormat("0.00", symbols);
        this.amountFormat.setGroupingUsed(false);
    }

    @Transactional(readOnly = true)
    public DocumentPdfDTO getFacturaData(Long id) {
        return buildComprobanteData(id, TipoComprobanteVenta.FACTURA);
    }

    @Transactional(readOnly = true)
    public DocumentPdfDTO getBoletaData(Long id) {
        return buildComprobanteData(id, TipoComprobanteVenta.BOLETA);
    }

    @Transactional(readOnly = true)
    public DocumentPdfDTO getNotaPedidoData(Long id) {
        NotaPedido nota = notaPedidoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        DocumentPdfDTO dto = baseDto();
        dto.setDocumento(buildDocumentoNotaPedido(nota));
        dto.setCliente(buildCliente(nota.getCliente(), nota.getDireccion()));
        dto.setItems(buildNotaPedidoItems(nota.getDetalles()));
        dto.setTotales(buildTotales(nota.getSubtotal(), nota.getIgv(), nota.getTotal()));
        dto.setTotalEnLetras("SON: " + NumeroALetras.convertir(nota.getTotal()));
        dto.setHashTexto("");
        dto.setHashTextoCorto("");
        dto.setQrDataUri("");
        dto.setLegalTexto("");
        dto.setVendedor(buildVendedorApellidos(nota.getVendedor()));
        dto.setCreadoPor(defaultValue(resolveUsuarioNombre(nota.getUsuario()), "-"));
        dto.setAprobadoPor(null);
        return dto;
    }

    private DocumentPdfDTO buildComprobanteData(Long id, TipoComprobanteVenta tipo) {
        ComprobanteVenta comprobante = comprobanteVentaRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getTipo() != tipo) {
            throw new IllegalArgumentException("Tipo de comprobante no corresponde");
        }
        logger.debug("PDF totales comprobante id={} subtotal={} igv={} total={}",
                comprobante.getId(), comprobante.getSubtotal(), comprobante.getIgv(), comprobante.getTotal());
        DocumentPdfDTO dto = baseDto();
        dto.setDocumento(buildDocumentoComprobante(comprobante));
        dto.setCliente(buildCliente(comprobante));
        dto.setItems(buildComprobanteItems(comprobante.getDetalles()));
        dto.setTotales(buildTotales(comprobante.getSubtotal(), comprobante.getIgv(), comprobante.getTotal()));
        dto.setTotalEnLetras("SON: " + NumeroALetras.convertir(comprobante.getTotal()));
        String sunatHash = defaultValue(comprobante.getSunatHash(), "");
        if (sunatHash.isBlank()) {
            dto.setHashTexto("-");
            dto.setHashTextoCorto("-");
            dto.setQrDataUri("");
        } else {
            dto.setHashTexto(sunatHash);
            dto.setHashTextoCorto(shortenHash(sunatHash));
            dto.setQrDataUri(qrService.toBase64DataUri(qrService.generatePng(sunatHash, 200)));
        }
        dto.setCreadoPor(defaultValue(resolveUsuarioNombre(comprobante.getUsuario()), "-"));
        dto.setAprobadoPor(resolveUsuarioNombre(comprobante.getEmitidoPor()));
        return dto;
    }

    private DocumentPdfDTO baseDto() {
        DocumentPdfDTO dto = new DocumentPdfDTO();
        dto.setEmisor(buildEmisor());
        dto.setLegalTexto(LEGAL_TEXT);
        dto.setItems(new ArrayList<>());
        return dto;
    }

    private DocumentPdfDTO.EmisorDTO buildEmisor() {
        DocumentPdfDTO.EmisorDTO emisor = new DocumentPdfDTO.EmisorDTO();
        emisor.setRuc(defaultValue(emisorProperties.getRuc(), "-"));
        emisor.setRazonSocial(defaultValue(emisorProperties.getRazonSocial(), "-"));
        emisor.setDireccion(defaultValue(emisorProperties.getDireccion(), "-"));
        emisor.setCorreo(defaultValue(emisorProperties.getCorreo(), "-"));
        emisor.setCelular(defaultValue(emisorProperties.getCelular(), "-"));
        emisor.setCuentasPagoTexto(resolveCuentasPagoTexto());
        return emisor;
    }

    private String resolveCuentasPagoTexto() {
        List<String> lines = new ArrayList<>();
        addCuentaLine(lines, emisorProperties.getCuentasPagoTexto());
        addCuentaLine(lines, emisorProperties.getCuentasPagoTexto2());
        addCuentaLine(lines, emisorProperties.getCuentasPagoTexto3());
        if (lines.isEmpty()) {
            return "";
        }
        return String.join("\n", lines);
    }

    private void addCuentaLine(List<String> lines, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        lines.add(value.trim());
    }

    private DocumentPdfDTO.DocumentoDTO buildDocumentoComprobante(ComprobanteVenta comprobante) {
        DocumentPdfDTO.DocumentoDTO documento = new DocumentPdfDTO.DocumentoDTO();
        documento.setTipoCodigo(resolveTipoCodigo(comprobante.getTipo()));
        documento.setTipoTexto(resolveTipoTexto(comprobante.getTipo()));
        documento.setSerie(defaultValue(comprobante.getSerie(), "-"));
        documento.setCorrelativo(padCorrelativo(comprobante.getCorrelativo()));
        documento.setNumero(resolveNumero(comprobante.getNumero(), documento.getSerie(), documento.getCorrelativo()));
        documento.setFechaEmision(formatDate(resolveFechaEmision(comprobante.getFechaEmisionReal(),
                comprobante.getFechaEmision(), comprobante.getFechaBorrador())));
        documento.setMoneda("PEN");
        documento.setFormaPago(resolveFormaPago(comprobante));
        return documento;
    }

    private DocumentPdfDTO.DocumentoDTO buildDocumentoNotaPedido(NotaPedido nota) {
        DocumentPdfDTO.DocumentoDTO documento = new DocumentPdfDTO.DocumentoDTO();
        documento.setTipoCodigo("NP");
        documento.setTipoTexto("NOTA DE PEDIDO");
        documento.setSerie(defaultValue(nota.getSerie(), "-"));
        documento.setCorrelativo(padCorrelativo(nota.getCorrelativo()));
        String numero = nota.getNumero();
        if (numero != null && !numero.isBlank()) {
            documento.setNumero(numero);
        } else if (!Objects.equals(documento.getSerie(), "-")
                && !Objects.equals(documento.getCorrelativo(), "-")) {
            documento.setNumero(documento.getSerie() + "-" + documento.getCorrelativo());
        } else {
            documento.setNumero("-");
        }
        documento.setFechaEmision(formatDate(resolveFechaEmision(nota.getFechaAprobacion(),
                nota.getFechaCreacion(), nota.getFechaActualizacion())));
        documento.setMoneda("PEN");
        return documento;
    }

    private DocumentPdfDTO.ClienteDTO buildCliente(ComprobanteVenta comprobante) {
        Cliente cliente = comprobante.getCliente();
        DocumentPdfDTO.ClienteDTO dto = new DocumentPdfDTO.ClienteDTO();
        String tipoDoc = resolveTipoDocumento(cliente);
        String numDoc = defaultValue(comprobante.getReceptorNumDoc(), cliente != null ? cliente.getNumeroDocumento() : "-");
        String razonSocial = defaultValue(comprobante.getReceptorNombre(), resolveNombreCliente(cliente));
        dto.setTipoDoc(tipoDoc);
        dto.setNumDoc(defaultValue(numDoc, "-"));
        dto.setRazonSocial(razonSocial);
        dto.setDireccion(defaultValue(resolveDireccionCliente(comprobante),
                cliente != null ? cliente.getDireccion() : "-"));
        return dto;
    }

    private DocumentPdfDTO.ClienteDTO buildCliente(Cliente cliente, String direccion) {
        DocumentPdfDTO.ClienteDTO dto = new DocumentPdfDTO.ClienteDTO();
        dto.setTipoDoc(resolveTipoDocumento(cliente));
        dto.setNumDoc(defaultValue(cliente.getNumeroDocumento(), "-"));
        dto.setRazonSocial(resolveNombreCliente(cliente));
        dto.setDireccion(defaultValue(direccion, defaultValue(cliente.getDireccion(), "-")));
        return dto;
    }

    private List<DocumentPdfDTO.ItemDTO> buildComprobanteItems(List<ComprobanteVentaDetalle> detalles) {
        List<DocumentPdfDTO.ItemDTO> items = new ArrayList<>();
        if (detalles == null) {
            return items;
        }
        for (ComprobanteVentaDetalle detalle : detalles) {
            DocumentPdfDTO.ItemDTO item = new DocumentPdfDTO.ItemDTO();
            item.setCantidad(defaultValue(detalle.getCantidad(), 0).toString());
            item.setDescripcion(buildDescripcionPdf(detalle.getProducto()));
            BigDecimal unitario = defaultValue(detalle.getPrecioUnitario(), BigDecimal.ZERO);
            item.setPrecioUnitario(formatAmount(unitario));
            item.setDescuento("");
            BigDecimal totalItem = resolveTotal(detalle.getTotalItem(), detalle.getTotal());
            item.setTotalItem(formatAmount(totalItem));
            trace100Pdf("PDF_COMPROBANTE_ITEM",
                    detalle.getComprobanteVenta() != null ? detalle.getComprobanteVenta().getId() : null,
                    detalle.getProducto() != null ? detalle.getProducto().getId() : null,
                    detalle.getCantidad(),
                    unitario,
                    totalItem);
            if (detalle.getProducto() != null && detalle.getProducto().getNombre() != null
                    && "PRECIOF".equalsIgnoreCase(detalle.getProducto().getNombre().trim())) {
                logger.debug("[PDF_PRECIOF] prodId={} nombre={} qty={} unit={} totalItem={} total={}",
                        detalle.getProducto().getId(),
                        detalle.getProducto().getNombre(),
                        detalle.getCantidad(),
                        item.getPrecioUnitario(),
                        item.getTotalItem(),
                        formatAmount(detalle.getTotal()));
            }
            items.add(item);
        }
        return items;
    }

    private List<DocumentPdfDTO.ItemDTO> buildNotaPedidoItems(List<NotaPedidoDetalle> detalles) {
        List<DocumentPdfDTO.ItemDTO> items = new ArrayList<>();
        if (detalles == null) {
            return items;
        }
        for (NotaPedidoDetalle detalle : detalles) {
            DocumentPdfDTO.ItemDTO item = new DocumentPdfDTO.ItemDTO();
            item.setCantidad(defaultValue(detalle.getCantidad(), 0).toString());
            item.setDescripcion(resolveDescripcion(detalle.getProducto() != null
                    ? detalle.getProducto().getNombre() : null));
            BigDecimal unitario = detalle.getPrecioUnitarioFinal() != null
                    ? detalle.getPrecioUnitarioFinal()
                    : defaultValue(detalle.getPrecioUnitario(), BigDecimal.ZERO);
            item.setPrecioUnitario(formatAmount(unitario));
            item.setDescuento("");
            BigDecimal totalItem = resolveTotal(detalle.getTotalItem(), detalle.getTotal());
            item.setTotalItem(formatAmount(totalItem));
            trace100Pdf("PDF_NOTA_ITEM",
                    detalle.getNotaPedido() != null ? detalle.getNotaPedido().getId() : null,
                    detalle.getProducto() != null ? detalle.getProducto().getId() : null,
                    detalle.getCantidad(),
                    unitario,
                    totalItem);
            if (detalle.getProducto() != null && detalle.getProducto().getNombre() != null
                    && "PRECIOF".equalsIgnoreCase(detalle.getProducto().getNombre().trim())) {
                logger.debug("[PDF_NP_PRECIOF] prodId={} nombre={} qty={} unit={} totalItem={} total={}",
                        detalle.getProducto().getId(),
                        detalle.getProducto().getNombre(),
                        detalle.getCantidad(),
                        item.getPrecioUnitario(),
                        item.getTotalItem(),
                        formatAmount(detalle.getTotal()));
            }
            items.add(item);
        }
        return items;
    }

    private DocumentPdfDTO.TotalesDTO buildTotales(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
        DocumentPdfDTO.TotalesDTO totales = new DocumentPdfDTO.TotalesDTO();
        totales.setSubtotal(formatAmount(subtotal));
        totales.setIgv(formatAmount(igv));
        totales.setTotal(formatAmount(total));
        return totales;
    }

    private String resolveTipoCodigo(TipoComprobanteVenta tipo) {
        if (tipo == TipoComprobanteVenta.FACTURA) {
            return "01";
        }
        if (tipo == TipoComprobanteVenta.BOLETA) {
            return "03";
        }
        return "-";
    }

    private String resolveTipoTexto(TipoComprobanteVenta tipo) {
        if (tipo == TipoComprobanteVenta.FACTURA) {
            return "FACTURA ELECTRONICA";
        }
        if (tipo == TipoComprobanteVenta.BOLETA) {
            return "BOLETA ELECTRONICA";
        }
        return "COMPROBANTE";
    }

    private String resolveNumero(String numero, String serie, String correlativo) {
        if (numero != null && !numero.isBlank()) {
            return numero;
        }
        if (Objects.equals(serie, "-") || Objects.equals(correlativo, "-")) {
            return "-";
        }
        return serie + " - " + correlativo;
    }

    private String resolveTipoDocumento(Cliente cliente) {
        if (cliente == null || cliente.getTipoDocumento() == null) {
            return "-";
        }
        String nombre = cliente.getTipoDocumento().getNombre();
        if (nombre != null && !nombre.isBlank()) {
            return nombre.toUpperCase();
        }
        String codigo = cliente.getTipoDocumento().getCodigo();
        String label = resolveTipoDocumentoCodigo(codigo);
        return label != null ? label : defaultValue(codigo, "-");
    }

    private String resolveTipoDocumentoCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        if ("6".equals(codigo)) {
            return "RUC";
        }
        if ("1".equals(codigo)) {
            return "DNI";
        }
        return null;
    }

    private String resolveNombreCliente(Cliente cliente) {
        if (cliente == null) {
            return "-";
        }
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder nombre = new StringBuilder();
        if (cliente.getApellidoPaterno() != null) {
            nombre.append(cliente.getApellidoPaterno()).append(" ");
        }
        if (cliente.getApellidoMaterno() != null) {
            nombre.append(cliente.getApellidoMaterno()).append(" ");
        }
        if (cliente.getNombres() != null) {
            nombre.append(cliente.getNombres());
        }
        String resultado = nombre.toString().trim();
        return resultado.isEmpty() ? "-" : resultado;
    }

    private String buildVendedorApellidos(com.factura.sistemafactura.entity.personas.Funcionario vendedor) {
        if (vendedor == null) {
            return "-";
        }
        StringBuilder nombre = new StringBuilder();
        if (vendedor.getApellidoPaterno() != null && !vendedor.getApellidoPaterno().isBlank()) {
            nombre.append(vendedor.getApellidoPaterno().trim());
        }
        if (vendedor.getApellidoMaterno() != null && !vendedor.getApellidoMaterno().isBlank()) {
            if (nombre.length() > 0) {
                nombre.append(" ");
            }
            nombre.append(vendedor.getApellidoMaterno().trim());
        }
        String resultado = nombre.toString().trim();
        return resultado.isEmpty() ? "-" : resultado;
    }

    private String resolveDireccionCliente(ComprobanteVenta comprobante) {
        if (comprobante.getDireccion() != null && !comprobante.getDireccion().isBlank()) {
            return comprobante.getDireccion();
        }
        Cliente cliente = comprobante.getCliente();
        return cliente != null ? cliente.getDireccion() : null;
    }

    private String resolveUsuarioNombre(com.factura.sistemafactura.entity.personas.Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        if (usuario.getPersona() != null && !usuario.getPersona().isBlank()) {
            return usuario.getPersona();
        }
        return usuario.getUsuario();
    }

    private String resolveFormaPago(ComprobanteVenta comprobante) {
        String forma = comprobante.getFormaPago() != null ? comprobante.getFormaPago().name() : null;
        String medio = comprobante.getTipoPago() != null ? comprobante.getTipoPago().name() : null;
        if (forma != null && medio != null) {
            return forma + " / " + medio;
        }
        if (forma != null) {
            return forma;
        }
        if (medio != null) {
            return medio;
        }
        return "-";
    }

    private String padCorrelativo(Integer correlativo) {
        if (correlativo == null) {
            return "-";
        }
        return String.format("%08d", correlativo);
    }

    private LocalDateTime resolveFechaEmision(LocalDateTime primary, LocalDateTime fallback, LocalDateTime last) {
        if (primary != null) {
            return primary;
        }
        if (fallback != null) {
            return fallback;
        }
        return last;
    }

    private String formatDate(LocalDateTime date) {
        if (date == null) {
            return "-";
        }
        return date.format(DATE_FORMAT);
    }

    private String formatAmount(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return amountFormat.format(value);
    }

    private boolean isTrace100(BigDecimal unitConIgv, Integer qty) {
        if (unitConIgv == null || qty == null) {
            return false;
        }
        if (qty != 1) {
            return false;
        }
        return unitConIgv.setScale(2, java.math.RoundingMode.HALF_UP).compareTo(TRACE_UNIT_100) == 0;
    }

    private String fmt(BigDecimal value) {
        return IgvCalculator.toPlainScale(value);
    }

    private void trace100Pdf(String stage, Long docId, Long prodId, Integer qty, BigDecimal unitConIgv, BigDecimal totalItem) {
        if (!isTrace100(unitConIgv, qty)) {
            return;
        }
        logger.info("[TRACE_100] stage={} docId={} prodId={} qty={} unit={} totalItem={}",
                stage,
                docId,
                prodId,
                qty,
                fmt(unitConIgv),
                fmt(totalItem));
    }

    private BigDecimal resolveTotal(BigDecimal totalItem, BigDecimal total) {
        if (totalItem != null) {
            return totalItem;
        }
        return total != null ? total : BigDecimal.ZERO;
    }

    private BigDecimal resolveDescuento(BigDecimal subtotalItem, BigDecimal totalItem) {
        if (subtotalItem == null || totalItem == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal descuento = subtotalItem.subtract(totalItem);
        if (descuento.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return descuento;
    }

    private String resolveDescripcion(String value) {
        return defaultValue(value, "-");
    }

    private String buildDescripcionPdf(Producto producto) {
        if (producto == null) {
            return "-";
        }
        String nombre = resolveDescripcion(producto.getNombre());
        String codigo = producto.getCodigoInventario();
        if (codigo == null || codigo.isBlank()) {
            return nombre;
        }
        String codigoTrim = codigo.trim();
        if (nombre == null || nombre.isBlank() || "-".equals(nombre)) {
            return codigoTrim;
        }
        return codigoTrim + " - " + nombre;
    }

    private String defaultValue(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }

    private <T> T defaultValue(T value, T fallback) {
        return value != null ? value : fallback;
    }

    private String buildQrText(DocumentPdfDTO dto) {
        String numero = dto.getDocumento() != null ? dto.getDocumento().getNumero() : "-";
        String total = dto.getTotales() != null ? dto.getTotales().getTotal() : "0.00";
        String fecha = dto.getDocumento() != null ? dto.getDocumento().getFechaEmision() : "-";
        String ruc = dto.getEmisor() != null ? dto.getEmisor().getRuc() : "-";
        String tipo = dto.getDocumento() != null ? dto.getDocumento().getTipoCodigo() : "-";
        return ruc + "|" + tipo + "|" + numero + "|" + total + "|" + fecha;
    }

    private String shortenHash(String hash) {
        if (hash == null || hash.isBlank()) {
            return "-";
        }
        return hash.length() <= 50 ? hash : hash.substring(0, 50);
    }
}
