package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaCreditoDetalle;
import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import com.factura.sistemafactura.entity.facturacion.NotaDebitoDetalle;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.ModoNota;
import com.factura.sistemafactura.entity.enums.MotivoNotaCredito;
import com.factura.sistemafactura.entity.enums.MotivoNotaDebito;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaDebitoRepository;
import com.factura.sistemafactura.service.ubigeo.UbigeoResolverService;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import com.factura.sistemafactura.sunat.util.CdrParser;
import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.sunat.client.SunatSoapClient;
import com.factura.sistemafactura.sunat.client.SunatSoapFaultException;
import com.factura.sistemafactura.sunat.builder.UblCreditNoteXmlBuilder;
import com.factura.sistemafactura.sunat.builder.UblDebitNoteXmlBuilder;
import com.factura.sistemafactura.sunat.util.XmlSigner;
import com.factura.sistemafactura.sunat.util.ZipUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class NotaSunatService {

    private static final Logger log = LoggerFactory.getLogger(NotaSunatService.class);
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final String SERIE_NOTA_CREDITO = "FC01";
    private static final String SERIE_NOTA_DEBITO = "FD01";
    private static final BigDecimal TOLERANCIA = new BigDecimal("0.01");
    private static final DateTimeFormatter RETRY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UbigeoResolverService ubigeoResolverService;
    private final NotaCreditoRepository notaCreditoRepository;
    private final NotaDebitoRepository notaDebitoRepository;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;
    private final UblCreditNoteXmlBuilder creditBuilder;
    private final UblDebitNoteXmlBuilder debitBuilder;

    public NotaSunatService(SunatProperties sunatProperties,
            EmisorProperties emisorProperties,
            UbigeoResolverService ubigeoResolverService,
            NotaCreditoRepository notaCreditoRepository,
            NotaDebitoRepository notaDebitoRepository) {
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.ubigeoResolverService = ubigeoResolverService;
        this.notaCreditoRepository = notaCreditoRepository;
        this.notaDebitoRepository = notaDebitoRepository;
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.cdrParser = new CdrParser();
        this.creditBuilder = new UblCreditNoteXmlBuilder(emisorProperties);
        this.debitBuilder = new UblDebitNoteXmlBuilder(emisorProperties);
    }

    @Transactional
    public SunatNotaResultado enviarNotaCredito(NotaCredito nota) {
        NotaCredito actual = resolveNotaCredito(nota);
        validarNotaCreditoOrThrow(actual);
        ComprobanteVenta comprobante = actual.getComprobanteVenta();
        String numeroNota = buildNumero(actual.getSerie(), actual.getCorrelativo());
        String referencia = resolveComprobanteNumero(comprobante);
        log.info("[SUNAT_NOTA_SEND] tipo=NC notaId={} numero={} ref={} url={} mock={}",
                actual.getId(), numeroNota, referencia, sunatProperties.getUrl(), sunatProperties.isMock());
        String xml = creditBuilder.buildCreditNoteXml(actual, resolveAddress(comprobante));
        return enviarNota(actual.getId(), comprobante, numeroNota, "07", xml, "NC", actual.getSunatEstado());
    }

    @Transactional
    public SunatNotaResultado enviarNotaDebito(NotaDebito nota) {
        NotaDebito actual = resolveNotaDebito(nota);
        validarNotaDebitoOrThrow(actual);
        ComprobanteVenta comprobante = actual.getComprobanteVenta();
        String numeroNota = buildNumero(actual.getSerie(), actual.getCorrelativo());
        String referencia = resolveComprobanteNumero(comprobante);
        log.info("[SUNAT_NOTA_SEND] tipo=ND notaId={} numero={} ref={} url={} mock={}",
                actual.getId(), numeroNota, referencia, sunatProperties.getUrl(), sunatProperties.isMock());
        String xml = debitBuilder.buildDebitNoteXml(actual, resolveAddress(comprobante));
        return enviarNota(actual.getId(), comprobante, numeroNota, "08", xml, "ND", actual.getSunatEstado());
    }

    private SunatNotaResultado enviarNota(Long notaId, ComprobanteVenta comprobante, String numero, String tipoDoc,
            String xml, String tipoLog, SunatEstado estadoActual) {
        if (comprobante == null) {
            throw new IllegalArgumentException("Comprobante de referencia inválido");
        }
        validarDatosSunat(comprobante);
        if (numero == null || numero.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota no está numerada. Debe emitirse primero.");
        }
        if (sunatProperties.getRuc() == null || sunatProperties.getRuc().isBlank()) {
            throw new IllegalStateException("Falta sunat.ruc");
        }

        String baseName = sunatProperties.getRuc() + "-" + tipoDoc + "-" + numero;
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        Path evidenceDir = resolveEvidenceDir(numero, evidence);
        if (estadoActual == SunatEstado.RECHAZADA) {
            log.warn("[SUNAT_NOTA_RETRY] tipo={} notaId={} motivo={}", tipoLog, notaId, acortar(resolveSunatMensajeActual(tipoLog, notaId)));
        }
        if (estadoActual == SunatEstado.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya aceptada por SUNAT");
        }

        String certPathResolved = null;
        if (!sunatProperties.isMock()) {
            certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        }

        String suffix = buildRetrySuffix(estadoActual);
        if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveUnsigned())) {
            saveEvidenceText(evidenceDir, baseName + suffix + ".xml", xml);
        }
        XmlSigner.SignedXmlResult signed = buildSignedXml(xml, certPathResolved);
        if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveSigned())) {
            saveEvidenceText(evidenceDir, baseName + suffix + "-signed.xml", signed.getXmlFirmado());
        }
        if (sunatProperties.isMock()) {
            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = SunatEstado.ACEPTADA;
            result.sunatMensaje = "Simulado";
            result.sunatHash = signed.getSignatureValue();
            result.fechaEnvio = LocalDateTime.now(ZONA_LIMA);
            result.fechaRespuesta = result.fechaEnvio;
            return result;
        }

        try {
            byte[] zipBytes = zipUtil.zip(baseName + ".xml", signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveZip())) {
                saveEvidenceBytes(evidenceDir, baseName + suffix + ".zip", zipBytes);
            }
            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            byte[] cdrZip = soapClient.sendBill(
                    sunatProperties.getUrl(),
                    username,
                    sunatProperties.getClave(),
                    baseName + ".zip",
                    zipBytes);

            String responseCode = null;
            String description = null;
            if (cdrZip != null && cdrZip.length > 0) {
                if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveCdr())) {
                    saveEvidenceBytes(evidenceDir, "R-" + baseName + suffix + ".zip", cdrZip);
                }
                byte[] cdrXml = zipUtil.unzipFirst(cdrZip);
                CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                responseCode = cdr.getResponseCode();
                description = cdr.getDescription();
            }

            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = esAceptado(responseCode) ? SunatEstado.ACEPTADA : SunatEstado.RECHAZADA;
            result.sunatMensaje = acortar(description);
            result.sunatHash = signed.getSignatureValue();
            result.fechaEnvio = LocalDateTime.now(ZONA_LIMA);
            result.fechaRespuesta = result.fechaEnvio;
            return result;
        } catch (SunatSoapFaultException ex) {
            throw new IllegalStateException("SUNAT SOAPFault: " + acortar(ex.getFaultString()));
        } catch (Exception ex) {
            throw new IllegalStateException("Error enviando a SUNAT: " + acortar(ex.getMessage()));
        }
    }

    private AddressInfo resolveAddress(ComprobanteVenta comprobante) {
        try {
            return ubigeoResolverService.resolveReceptorFromComprobante(comprobante);
        } catch (IllegalStateException ex) {
            return null;
        }
    }

    private String buildNumero(String serie, Integer correlativo) {
        if (serie == null || correlativo == null) {
            return null;
        }
        return serie + "-" + String.format("%08d", correlativo);
    }

    private String resolveComprobanteNumero(ComprobanteVenta comp) {
        if (comp == null) {
            return null;
        }
        if (comp.getNumero() != null && !comp.getNumero().isBlank()) {
            return comp.getNumero();
        }
        if (comp.getSerie() != null && comp.getCorrelativo() != null) {
            return comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        return null;
    }

    private void validarDatosSunat(ComprobanteVenta comp) {
        List<String> faltantes = new ArrayList<>();
        if (sunatProperties.getUrl() == null || sunatProperties.getUrl().isBlank()) {
            faltantes.add("sunat.url");
        }
        if (sunatProperties.getRuc() == null || sunatProperties.getRuc().isBlank()) {
            faltantes.add("sunat.ruc");
        }
        if (emisorProperties.getRuc() == null || emisorProperties.getRuc().isBlank()) {
            faltantes.add("emisor.ruc");
        }
        if (emisorProperties.getRazonSocial() == null || emisorProperties.getRazonSocial().isBlank()) {
            faltantes.add("emisor.razon_social");
        }
        if (emisorProperties.getDireccion() == null || emisorProperties.getDireccion().isBlank()) {
            faltantes.add("emisor.direccion");
        }
        if (emisorProperties.getUbigeo() == null || emisorProperties.getUbigeo().isBlank()) {
            faltantes.add("emisor.ubigeo");
        }
        if (emisorProperties.getDepartamento() == null || emisorProperties.getDepartamento().isBlank()) {
            faltantes.add("emisor.departamento");
        }
        if (emisorProperties.getProvincia() == null || emisorProperties.getProvincia().isBlank()) {
            faltantes.add("emisor.provincia");
        }
        if (emisorProperties.getDistrito() == null || emisorProperties.getDistrito().isBlank()) {
            faltantes.add("emisor.distrito");
        }
        if (emisorProperties.getPais() == null || emisorProperties.getPais().isBlank()) {
            faltantes.add("emisor.pais");
        }
        if (sunatProperties.getUsuario() == null || sunatProperties.getUsuario().isBlank()) {
            faltantes.add("sunat.usuario");
        }
        if (sunatProperties.getClave() == null || sunatProperties.getClave().isBlank()) {
            faltantes.add("sunat.clave");
        }
        if (!sunatProperties.isMock()) {
            if (sunatProperties.getCertPath() == null || sunatProperties.getCertPath().isBlank()) {
                faltantes.add("sunat.cert.path");
            }
            if (sunatProperties.getCertPassword() == null || sunatProperties.getCertPassword().isBlank()) {
                faltantes.add("sunat.cert.password");
            }
        }

        if (comp.getReceptorTipoDoc() == null || comp.getReceptorTipoDoc().isBlank()) {
            faltantes.add("receptor.tipo_doc");
        }
        if (comp.getReceptorNumDoc() == null || comp.getReceptorNumDoc().isBlank()) {
            faltantes.add("receptor.numero_doc");
        }
        if (comp.getReceptorNombre() == null || comp.getReceptorNombre().isBlank()) {
            faltantes.add("receptor.nombre");
        }

        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Datos incompletos para SUNAT: " + String.join(", ", faltantes));
        }
    }

    private XmlSigner.SignedXmlResult buildSignedXml(String xml, String certPathResolved) {
        if (!sunatProperties.isMock()) {
            String certPath = resolveCertPathOrThrow(sunatProperties.getCertPath());
            return xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
        }
        if (certPathResolved != null) {
            try {
                return xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
            } catch (IllegalStateException ex) {
                return new XmlSigner.SignedXmlResult(xml, "MOCK");
            }
        }
        return new XmlSigner.SignedXmlResult(xml, "MOCK");
    }

    private NotaCredito resolveNotaCredito(NotaCredito nota) {
        if (nota == null || nota.getId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nota de crédito inválida");
        }
        NotaCredito actual = notaCreditoRepository.findById(nota.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Nota de crédito no encontrada"));
        actual.getDetalles().size();
        if (actual.getComprobanteVenta() != null) {
            actual.getComprobanteVenta().getId();
        }
        return actual;
    }

    private NotaDebito resolveNotaDebito(NotaDebito nota) {
        if (nota == null || nota.getId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nota de débito inválida");
        }
        NotaDebito actual = notaDebitoRepository.findById(nota.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Nota de débito no encontrada"));
        actual.getDetalles().size();
        if (actual.getComprobanteVenta() != null) {
            actual.getComprobanteVenta().getId();
        }
        return actual;
    }

    private void validarNotaCreditoOrThrow(NotaCredito nota) {
        validarEstadoFlujo(nota.getEstado(), nota.getSunatEstado());
        validarNumeracion(nota.getSerie(), nota.getCorrelativo(), SERIE_NOTA_CREDITO);
        validarComprobanteReferencia(nota.getComprobanteVenta());
        validarMotivoCredito(nota.getMotivoCodigo(), nota.getMotivoDescripcion());
        validarTotalesNota(nota.getId(), nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        validarDetallesCredito(nota);
        validarAfectaStockCredito(nota);
    }

    private void validarNotaDebitoOrThrow(NotaDebito nota) {
        validarEstadoFlujo(nota.getEstado(), nota.getSunatEstado());
        validarNumeracion(nota.getSerie(), nota.getCorrelativo(), SERIE_NOTA_DEBITO);
        validarComprobanteReferencia(nota.getComprobanteVenta());
        validarMotivoDebito(nota.getMotivoCodigo(), nota.getMotivoDescripcion());
        validarTotalesNota(nota.getId(), nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        validarDetallesDebito(nota);
    }

    private void validarEstadoFlujo(EstadoComprobanteNota estado, SunatEstado sunatEstado) {
        if (estado != EstadoComprobanteNota.EMITIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota debe estar en estado EMITIDA");
        }
        if (sunatEstado == SunatEstado.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya aceptada por SUNAT");
        }
        if (sunatEstado != null && sunatEstado != SunatEstado.PENDIENTE && sunatEstado != SunatEstado.RECHAZADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Estado SUNAT inválido para enviar");
        }
    }

    private void validarNumeracion(String serie, Integer correlativo, String serieEsperada) {
        if (serie == null || correlativo == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota no está numerada. Debe emitirse primero.");
        }
        if (!serieEsperada.equals(serie)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Serie inválida para nota");
        }
    }

    private void validarComprobanteReferencia(ComprobanteVenta comp) {
        if (comp == null || comp.getId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Comprobante de referencia inválido");
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Comprobante no emitido");
        }
        if (comp.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede emitir nota sobre comprobante no aceptado");
        }
        if (comp.getTipo() != TipoComprobanteVenta.FACTURA && comp.getTipo() != TipoComprobanteVenta.BOLETA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tipo de comprobante inválido");
        }
        String numero = resolveComprobanteNumero(comp);
        if (numero == null || numero.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Comprobante sin numeración");
        }
    }

    private void validarMotivoCredito(String codigo, String descripcion) {
        if (codigo == null || codigo.isBlank() || descripcion == null || descripcion.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Falta motivo SUNAT (codigo/descripcion)");
        }
        if (MotivoNotaCredito.fromCodigo(codigo).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo SUNAT inválido");
        }
    }

    private void validarMotivoDebito(String codigo, String descripcion) {
        if (codigo == null || codigo.isBlank() || descripcion == null || descripcion.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Falta motivo SUNAT (codigo/descripcion)");
        }
        if (MotivoNotaDebito.fromCodigo(codigo).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo SUNAT inválido");
        }
    }

    private void validarTotalesNota(Long notaId, BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
        validarMontoNoNegativo(notaId, "subtotal", subtotal);
        validarMontoNoNegativo(notaId, "igv", igv);
        validarMontoNoNegativo(notaId, "total", total);
        if (subtotal == null || igv == null || total == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Totales incompletos");
        }
        if (!equalWithTolerance(subtotal.add(igv), total)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Totales inconsistentes (subtotal + igv != total)");
        }
    }

    private void validarDetallesCredito(NotaCredito nota) {
        List<NotaCreditoDetalle> detalles = nota.getDetalles();
        if (detalles == null || detalles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "La nota no tiene detalles");
        }
        for (NotaCreditoDetalle det : detalles) {
            if (det.getCantidad() == null || det.getCantidad() <= 0) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Cantidad inválida en detalle");
            }
            if (det.getIgvPorcentaje() == null || det.getPrecioIncluyeIgv() == null) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con configuración IGV incompleta");
            }
        }
        if (nota.getModo() == ModoNota.ITEM && detalles.stream().anyMatch(d -> d.getProducto() == null)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle sin producto en modo ITEM");
        }
        validarDetallesTotales(nota.getId(), detalles, nota.getSubtotal(), nota.getIgv(), nota.getTotal());
    }

    private void validarDetallesDebito(NotaDebito nota) {
        List<NotaDebitoDetalle> detalles = nota.getDetalles();
        if (detalles == null || detalles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "La nota no tiene detalles");
        }
        for (NotaDebitoDetalle det : detalles) {
            if (det.getCantidad() == null || det.getCantidad() <= 0) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Cantidad inválida en detalle");
            }
            if (det.getIgvPorcentaje() == null || det.getPrecioIncluyeIgv() == null) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con configuración IGV incompleta");
            }
        }
        if (nota.getModo() == ModoNota.ITEM && detalles.stream().anyMatch(d -> d.getProducto() == null)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle sin producto en modo ITEM");
        }
        validarDetallesTotales(nota.getId(), detalles, nota.getSubtotal(), nota.getIgv(), nota.getTotal());
    }

    private void validarDetallesTotales(Long notaId, List<? extends Object> detalles,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
        BigDecimal sumaSubtotal = BigDecimal.ZERO;
        BigDecimal sumaIgv = BigDecimal.ZERO;
        BigDecimal sumaTotal = BigDecimal.ZERO;
        for (Object item : detalles) {
            if (item instanceof NotaCreditoDetalle) {
                NotaCreditoDetalle det = (NotaCreditoDetalle) item;
                validarDetalleMontos(notaId, det.getSubtotalItem(), det.getIgvItem(), det.getTotalItem());
                sumaSubtotal = sumaSubtotal.add(det.getSubtotalItem());
                sumaIgv = sumaIgv.add(det.getIgvItem());
                sumaTotal = sumaTotal.add(det.getTotalItem());
            } else if (item instanceof NotaDebitoDetalle) {
                NotaDebitoDetalle det = (NotaDebitoDetalle) item;
                validarDetalleMontos(notaId, det.getSubtotalItem(), det.getIgvItem(), det.getTotalItem());
                sumaSubtotal = sumaSubtotal.add(det.getSubtotalItem());
                sumaIgv = sumaIgv.add(det.getIgvItem());
                sumaTotal = sumaTotal.add(det.getTotalItem());
            }
        }
        if (subtotal == null || igv == null || total == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Totales incompletos");
        }
        if (!equalWithTolerance(sumaSubtotal, subtotal)
                || !equalWithTolerance(sumaIgv, igv)
                || !equalWithTolerance(sumaTotal, total)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Totales de detalle no coinciden con cabecera");
        }
    }

    private void validarDetalleMontos(Long notaId, BigDecimal subtotalItem, BigDecimal igvItem, BigDecimal totalItem) {
        if (subtotalItem == null || igvItem == null || totalItem == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con totales incompletos");
        }
        validarMontoNoNegativo(notaId, "detalle.subtotal_item", subtotalItem);
        validarMontoNoNegativo(notaId, "detalle.igv_item", igvItem);
        validarMontoNoNegativo(notaId, "detalle.total_item", totalItem);
        if (subtotalItem.compareTo(BigDecimal.ZERO) <= 0 || totalItem.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con total inválido");
        }
        if (!equalWithTolerance(subtotalItem.add(igvItem), totalItem)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con totales inconsistentes");
        }
    }

    private void validarAfectaStockCredito(NotaCredito nota) {
        if (Boolean.TRUE.equals(nota.getAfectaStock())) {
            String codigo = nota.getMotivoCodigo();
            if (codigo == null || (!codigo.equals("01") && !codigo.equals("06") && !codigo.equals("07"))) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo no permite afectar stock");
            }
            if (nota.getAlmacen() == null || nota.getAlmacen().getId() == null) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Debe seleccionar almacén para retorno físico");
            }
        }
    }

    private void validarMontoNoNegativo(Long notaId, String campo, BigDecimal valor) {
        if (valor != null && valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Monto negativo en " + campo + " (notaId=" + notaId + ")");
        }
    }

    private boolean equalWithTolerance(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return false;
        }
        return a.subtract(b).abs().compareTo(TOLERANCIA) <= 0;
    }

    private Path resolveEvidenceDir(String numero, SunatProperties.EvidenceProperties evidence) {
        if (!shouldSaveEvidence(evidence, evidence != null && evidence.isEnabled())) {
            return null;
        }
        String carpeta = numero != null ? numero : "NO_NUMERO";
        Path dir = resolveEvidenceRoot(evidence).resolve(carpeta);
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo crear carpeta de evidencias: {}", dir);
        }
        return dir;
    }

    private void saveEvidenceText(Path dir, String filename, String content) {
        if (dir == null || filename == null || content == null) {
            return;
        }
        saveEvidenceBytes(dir, filename, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private void saveEvidenceBytes(Path dir, String filename, byte[] data) {
        if (dir == null || filename == null || data == null) {
            return;
        }
        String resolvedName = resolveUniqueEvidenceName(dir, filename);
        Path target = dir.resolve(resolvedName);
        try {
            Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[SUNAT] Evidencia guardada: {}", target);
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo guardar evidencia {}: {}", target, acortar(ex.getMessage()));
        }
    }

    private Path resolveEvidenceRoot(SunatProperties.EvidenceProperties evidence) {
        String root = evidence != null ? evidence.getDir() : null;
        if (root == null || root.isBlank()) {
            root = "sunat-evidencias";
        }
        return Path.of(root);
    }

    private boolean shouldSaveEvidence(SunatProperties.EvidenceProperties evidence, boolean flag) {
        if (evidence == null || !evidence.isEnabled()) {
            return false;
        }
        return flag;
    }

    private String buildRetrySuffix(SunatEstado estado) {
        if (estado == SunatEstado.RECHAZADA) {
            return "-retry-" + LocalDateTime.now(ZONA_LIMA).format(RETRY_FORMAT);
        }
        return "";
    }

    private String resolveUniqueEvidenceName(Path dir, String filename) {
        Path candidate = dir.resolve(filename);
        if (!Files.exists(candidate)) {
            return filename;
        }
        String timestamp = LocalDateTime.now(ZONA_LIMA).format(RETRY_FORMAT);
        int dot = filename.lastIndexOf('.');
        if (dot > 0) {
            String base = filename.substring(0, dot);
            String ext = filename.substring(dot);
            return base + "-v-" + timestamp + ext;
        }
        return filename + "-v-" + timestamp;
    }

    private String resolveSunatMensajeActual(String tipo, Long notaId) {
        if ("NC".equals(tipo)) {
            return notaCreditoRepository.findById(notaId).map(NotaCredito::getSunatMensaje).orElse(null);
        }
        if ("ND".equals(tipo)) {
            return notaDebitoRepository.findById(notaId).map(NotaDebito::getSunatMensaje).orElse(null);
        }
        return null;
    }

    private String resolveCertPathOrThrow(String certPath) {
        if (certPath == null || certPath.isBlank()) {
            throw new IllegalStateException("No se encontró certificado PFX en sunat.cert.path");
        }
        String trimmed = certPath.trim();
        if (trimmed.startsWith("classpath:")) {
            trimmed = trimmed.substring("classpath:".length());
        }
        Path fsPath = Path.of(trimmed);
        if (fsPath.isAbsolute() && Files.exists(fsPath)) {
            return fsPath.toString();
        }

        ClassPathResource resource = new ClassPathResource(trimmed);
        if (resource.exists()) {
            try {
                Path temp = Files.createTempFile("sunat-cert-", ".pfx");
                Files.copy(resource.getInputStream(), temp, StandardCopyOption.REPLACE_EXISTING);
                temp.toFile().deleteOnExit();
                return temp.toString();
            } catch (IOException ex) {
                throw new IllegalStateException("No se pudo cargar certificado");
            }
        }

        if (Files.exists(fsPath)) {
            return fsPath.toString();
        }
        throw new IllegalStateException("No se encontró certificado PFX en sunat.cert.path");
    }

    private boolean esAceptado(String responseCode) {
        if (responseCode == null) {
            return false;
        }
        return "0".equals(responseCode) || "0000".equals(responseCode);
    }

    private String acortar(String mensaje) {
        if (mensaje == null) {
            return null;
        }
        String limpio = mensaje.replaceAll("\\s+", " ").trim();
        return limpio.length() > 255 ? limpio.substring(0, 255) : limpio;
    }

    public static class SunatNotaResultado {
        private SunatEstado sunatEstado;
        private String sunatMensaje;
        private String sunatHash;
        private String sunatTicket;
        private LocalDateTime fechaEnvio;
        private LocalDateTime fechaRespuesta;

        public SunatEstado getSunatEstado() {
            return sunatEstado;
        }

        public String getSunatMensaje() {
            return sunatMensaje;
        }

        public String getSunatHash() {
            return sunatHash;
        }

        public String getSunatTicket() {
            return sunatTicket;
        }

        public LocalDateTime getFechaEnvio() {
            return fechaEnvio;
        }

        public LocalDateTime getFechaRespuesta() {
            return fechaRespuesta;
        }
    }
}
