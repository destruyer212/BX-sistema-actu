package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaCabeceraDTO;
import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaDetalleDTO;
import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaViewDTO;
import com.factura.sistemafactura.dto.pdf.DocumentPdfDTO;
import com.factura.sistemafactura.repository.facturacion.FacturasAntiguasRepository;
import com.factura.sistemafactura.util.NumeroALetras;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class FacturasAntiguasService {

    private final FacturasAntiguasRepository repository;
    private final EmisorProperties emisorProperties;
    private final DecimalFormat amountFormat;

    public FacturasAntiguasService(FacturasAntiguasRepository repository, EmisorProperties emisorProperties) {
        this.repository = repository;
        this.emisorProperties = emisorProperties;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setDecimalSeparator('.');
        this.amountFormat = new DecimalFormat("0.00", symbols);
        this.amountFormat.setGroupingUsed(false);
    }

    @Transactional(readOnly = true)
    public Page<FacturaAntiguaCabeceraDTO> listar(String query, Pageable pageable) {
        return repository.findCabeceras(query, pageable);
    }

    @Transactional(readOnly = true)
    public FacturaAntiguaViewDTO obtenerFactura(Integer comprobanteId) {
        FacturaAntiguaCabeceraDTO cabecera = repository.findCabeceraById(comprobanteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comprobante no encontrado"));
        List<FacturaAntiguaDetalleDTO> detalles = repository.findDetallesById(comprobanteId);
        FacturaAntiguaViewDTO view = new FacturaAntiguaViewDTO();
        view.setCabecera(cabecera);
        view.setDetalles(detalles);
        return view;
    }

    public DocumentPdfDTO buildPdfDocument(FacturaAntiguaViewDTO view) {
        FacturaAntiguaCabeceraDTO cabecera = view.getCabecera();
        DocumentPdfDTO dto = new DocumentPdfDTO();
        dto.setEmisor(buildEmisor());
        dto.setDocumento(buildDocumento(cabecera));
        dto.setCliente(buildCliente(cabecera));
        dto.setItems(buildItems(view.getDetalles()));
        dto.setTotales(buildTotales(cabecera));
        dto.setTotalEnLetras("SON: " + NumeroALetras.convertir(cabecera.getTotal()));
        dto.setHashTexto("-");
        dto.setHashTextoCorto("-");
        dto.setQrDataUri("");
        dto.setLegalTexto("");
        dto.setCreadoPor(resolveUsuarioTexto(cabecera.getCreatedUser()));
        dto.setAprobadoPor(null);
        return dto;
    }

    public boolean isCredito(String tipoPago) {
        if (tipoPago == null || tipoPago.trim().isEmpty()) {
            return false;
        }
        String normalized = Normalizer.normalize(tipoPago, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim();
        return "CREDITO".equalsIgnoreCase(normalized);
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
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        lines.add(value.trim());
    }

    private DocumentPdfDTO.DocumentoDTO buildDocumento(FacturaAntiguaCabeceraDTO cabecera) {
        DocumentPdfDTO.DocumentoDTO documento = new DocumentPdfDTO.DocumentoDTO();
        documento.setTipoCodigo(resolveTipoCodigo(cabecera));
        documento.setTipoTexto(resolveTipoTexto(cabecera));
        documento.setSerie(defaultValue(cabecera.getSerieComprob(), "-"));
        documento.setCorrelativo(defaultValue(cabecera.getNumComprob(), "-"));
        documento.setNumero(resolveNumero(cabecera.getSerieComprob(), cabecera.getNumComprob()));
        documento.setFechaEmision("-");
        documento.setMoneda("PEN");
        documento.setFormaPago(defaultValue(cabecera.getTipoPago(), "-"));
        return documento;
    }

    private DocumentPdfDTO.ClienteDTO buildCliente(FacturaAntiguaCabeceraDTO cabecera) {
        DocumentPdfDTO.ClienteDTO cliente = new DocumentPdfDTO.ClienteDTO();
        cliente.setTipoDoc(resolveTipoDocumento(cabecera));
        cliente.setNumDoc(defaultValue(cabecera.getClienteDocumento(), "-"));
        cliente.setRazonSocial(defaultValue(cabecera.getClienteNombre(), "-"));
        cliente.setDireccion(defaultValue(cabecera.getClienteDireccion(), "-"));
        return cliente;
    }

    private List<DocumentPdfDTO.ItemDTO> buildItems(List<FacturaAntiguaDetalleDTO> detalles) {
        List<DocumentPdfDTO.ItemDTO> items = new ArrayList<>();
        if (detalles == null) {
            return items;
        }
        for (FacturaAntiguaDetalleDTO detalle : detalles) {
            DocumentPdfDTO.ItemDTO item = new DocumentPdfDTO.ItemDTO();
            item.setCantidad(detalle.getCantItem() != null ? detalle.getCantItem().toString() : "0");
            item.setDescripcion(defaultValue(detalle.getDescripcionItem(), "-"));
            item.setPrecioUnitario(formatAmount(detalle.getPrecioUniItem()));
            item.setDescuento("");
            item.setTotalItem(formatAmount(detalle.getTotalItem()));
            items.add(item);
        }
        return items;
    }

    private DocumentPdfDTO.TotalesDTO buildTotales(FacturaAntiguaCabeceraDTO cabecera) {
        DocumentPdfDTO.TotalesDTO totales = new DocumentPdfDTO.TotalesDTO();
        totales.setSubtotal(formatAmount(cabecera.getSubTotal()));
        totales.setIgv(formatAmount(cabecera.getIgvTotal()));
        totales.setTotal(formatAmount(cabecera.getTotal()));
        return totales;
    }

    private String resolveTipoTexto(FacturaAntiguaCabeceraDTO cabecera) {
        String serie = cabecera.getSerieComprob();
        if (serie != null && !serie.trim().isEmpty()) {
            String prefix = serie.trim().toUpperCase(Locale.ROOT);
            if (prefix.startsWith("B")) {
                return "BOLETA ELECTRONICA";
            }
        }
        return "FACTURA ELECTRONICA";
    }

    private String resolveTipoCodigo(FacturaAntiguaCabeceraDTO cabecera) {
        String serie = cabecera.getSerieComprob();
        if (serie != null && !serie.trim().isEmpty()) {
            String prefix = serie.trim().toUpperCase(Locale.ROOT);
            if (prefix.startsWith("B")) {
                return "03";
            }
        }
        return "01";
    }

    private String resolveNumero(String serie, String num) {
        if (serie != null && !serie.trim().isEmpty() && num != null && !num.trim().isEmpty()) {
            return serie.trim() + "-" + num.trim();
        }
        if (num != null && !num.trim().isEmpty()) {
            return num.trim();
        }
        return "-";
    }

    private String resolveTipoDocumento(FacturaAntiguaCabeceraDTO cabecera) {
        String documento = cabecera.getClienteDocumento();
        if (documento != null) {
            String digits = documento.replaceAll("\\D", "");
            if (digits.length() == 11) {
                return "RUC";
            }
            if (digits.length() == 8) {
                return "DNI";
            }
        }
        return "-";
    }

    private String resolveUsuarioTexto(Integer userId) {
        if (userId == null) {
            return "-";
        }
        return "USR " + userId;
    }

    private String formatAmount(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return amountFormat.format(value);
    }

    private String defaultValue(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value;
    }
}
