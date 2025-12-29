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
import com.factura.sistemafactura.sunat.util.SunatDocumentTypeResolver;
import com.factura.sistemafactura.sunat.util.XmlSigner;
import com.factura.sistemafactura.sunat.util.ZipUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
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
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class NotaSunatService {

    private static final Logger log = LoggerFactory.getLogger(NotaSunatService.class);
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final BigDecimal TOLERANCIA = new BigDecimal("0.01");
    private static final DateTimeFormatter RETRY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UbigeoResolverService ubigeoResolverService;
    private final NotaCreditoRepository notaCreditoRepository;
    private final NotaDebitoRepository notaDebitoRepository;
    private final Environment environment;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;
    private final UblCreditNoteXmlBuilder creditBuilder;
    private final UblDebitNoteXmlBuilder debitBuilder;
    private final SunatEvidenceWriter evidenceWriter;
    private final SunatEvidenceKeyResolver evidenceKeyResolver;

    public NotaSunatService(SunatProperties sunatProperties,
            EmisorProperties emisorProperties,
            UbigeoResolverService ubigeoResolverService,
            NotaCreditoRepository notaCreditoRepository,
            NotaDebitoRepository notaDebitoRepository,
            Environment environment,
            SunatEvidenceWriter evidenceWriter,
            SunatEvidenceKeyResolver evidenceKeyResolver) {
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.ubigeoResolverService = ubigeoResolverService;
        this.notaCreditoRepository = notaCreditoRepository;
        this.notaDebitoRepository = notaDebitoRepository;
        this.environment = environment;
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.cdrParser = new CdrParser();
        this.creditBuilder = new UblCreditNoteXmlBuilder(emisorProperties);
        this.debitBuilder = new UblDebitNoteXmlBuilder(emisorProperties);
        this.evidenceWriter = evidenceWriter;
        this.evidenceKeyResolver = evidenceKeyResolver;
    }

    @Transactional
    public SunatNotaResultado enviarNotaCredito(NotaCredito nota) {
        NotaCredito actual = resolveNotaCredito(nota);
        validarNotaCreditoOrThrow(actual);
        ComprobanteVenta comprobante = actual.getComprobanteVenta();
        SunatDocumentTypeResolver.ResolvedDocumentType docType = SunatDocumentTypeResolver.resolve(comprobante);
        logNcPreXml(actual, comprobante, docType);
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
        String traceId = UUID.randomUUID().toString();
        long startNs = System.nanoTime();
        boolean isNotaCredito = "07".equals(tipoDoc);
        logSunatConfigSnapshot(tipoLog, notaId);
        validarDatosSunat(comprobante);
        if (numero == null || numero.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota no está numerada. Debe emitirse primero.");
        }
        if (sunatProperties.getRuc() == null || sunatProperties.getRuc().isBlank()) {
            throw new IllegalStateException("Falta sunat.ruc");
        }
        SunatDocumentTypeResolver.ResolvedDocumentType docType = null;
        if (isNotaCredito) {
            docType = validarTipoDocumentoReferencia(notaId, comprobante);
        }
        if (isNotaCredito) {
            logNcSunat("inicio", notaId, estadoActual, startNs);
        }

        String baseName = sunatProperties.getRuc() + "-" + tipoDoc + "-" + numero;
        String docId = tipoDoc + "-" + numero;
        String flow = "07".equals(tipoDoc) ? "nota-credito" : "nota-debito";
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        if (estadoActual == SunatEstado.RECHAZADA) {
            log.warn("[SUNAT_NOTA_RETRY] tipo={} notaId={} motivo={}", tipoLog, notaId, acortar(resolveSunatMensajeActual(tipoLog, notaId)));
        }
        if (estadoActual == SunatEstado.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya aceptada por SUNAT");
        }

        LocalDateTime fechaEnvio = LocalDateTime.now(ZONA_LIMA);
        String certPathResolved = null;
        if (!sunatProperties.isMock()) {
            certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        }

        XmlSigner.SignedXmlResult signed = null;
        byte[] zipBytes = null;
        signed = buildSignedXml(xml, certPathResolved);
        String hashValue = resolveHash(signed);
        if (sunatProperties.isMock()) {
            zipBytes = zipUtil.zip(baseName + ".xml",
                    signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = SunatEstado.ACEPTADA;
            result.sunatMensaje = "Simulado";
            result.sunatHash = hashValue;
            result.fechaEnvio = fechaEnvio;
            result.fechaRespuesta = LocalDateTime.now(ZONA_LIMA);
            log.info("[SUNAT][{}][RESPUESTA] status=MOCK code=0 message=Simulado cdr=none", tipoLog);
            logDocumentoReferencia(notaId, comprobante, docType);
            logResultadoNota(tipoLog, result);
            boolean shouldSave = result.sunatEstado == SunatEstado.ACEPTADA || result.sunatEstado == SunatEstado.RECHAZADA;
            SunatEvidenceWriter.SaveResult saveResult = evidenceWriter.saveIfOutcomeWithResult(
                    traceId, flow, docId, shouldSave, signed.getXmlFirmado(), zipBytes, null, evidence);
            result.warning = applyEvidenceWarning(tipoLog, notaId, saveResult);
            if (isNotaCredito) {
                logNcSunat("respuesta", notaId, result.sunatEstado, startNs);
                logNcSunat("evidencia", notaId, result.sunatEstado, startNs);
            }
            return result;
        }

        try {
            zipBytes = zipUtil.zip(baseName + ".xml", signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            logDocumentoReferencia(notaId, comprobante, docType);
            SunatSoapClient.SoapResult soapResult = soapClient.sendBillWithTrace(
                    sunatProperties.getUrl(),
                    username,
                    sunatProperties.getClave(),
                    baseName + ".zip",
                    zipBytes);
            byte[] cdrZip = soapResult.getCdrZip();

            String responseCode = null;
            String description = null;
            if (cdrZip != null && cdrZip.length > 0) {
                String cdrBase = "R-" + baseName;
                if (!isZipMagic(cdrZip)) {
                    String hex = hexSnippet(cdrZip, 200);
                    String text = textSnippet(cdrZip, 200);
                    description = "CDR no es ZIP";
                    log.warn("[SUNAT][{}][CDR] zip.size={} magic=NO hex={} text={}", tipoLog, cdrZip.length, hex, text);
                    log.info("[SUNAT][{}][RESPUESTA] status=ERROR code=CDR message={}",
                            tipoLog,
                            acortar(description));
                } else {
                    CdrParser.ZipExtraction extraction = cdrParser.extractXmlFromZip(cdrZip);
                    List<String> entries = extraction.getEntries();
                    String entriesJoined = joinEntries(entries);
                    byte[] cdrXml = extraction.getXmlBytes();
                    if (cdrXml == null || cdrXml.length == 0) {
                        description = "CDR XML vacio";
                        log.warn("[SUNAT][{}][CDR] zip.size={} entries={} xml.size=0",
                                tipoLog, cdrZip.length, entriesJoined);
                        log.info("[SUNAT][{}][RESPUESTA] status=ERROR code=CDR message={}",
                                tipoLog,
                                acortar(description));
                    } else {
                        try {
                            CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                            responseCode = cdr.getResponseCode();
                            description = cdr.getDescription();
                            log.info("[SUNAT][{}][CDR] zip.size={} entries={} xml.size={} xml.name={}",
                                    tipoLog,
                                    cdrZip.length,
                                    entriesJoined,
                                    cdrXml.length,
                                    extraction.getXmlEntryName());
                            log.info("[SUNAT][{}][RESPUESTA] status={} code={} message={}",
                                    tipoLog,
                                    esAceptado(responseCode) ? "ACEPTADA" : "RECHAZADA",
                                    responseCode,
                                    acortar(description));
                        } catch (IllegalStateException ex) {
                            description = "No se pudo parsear CDR";
                            log.warn("[SUNAT][{}][CDR] Parse error xml.size={} entries={} snippet={}",
                                    tipoLog,
                                    cdrXml.length,
                                    entriesJoined,
                                    textSnippet(cdrXml, 200));
                            log.info("[SUNAT][{}][RESPUESTA] status=ERROR code=CDR message={}",
                                    tipoLog,
                                    acortar(description));
                        }
                    }
                }
            } else {
                description = "SIN_CDR (sin applicationResponse)";
                log.info("[SUNAT][{}][RESPUESTA] status=SIN_CDR code={} message={} cdr=none",
                        tipoLog,
                        responseCode,
                        acortar(description));
            }

            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = esAceptado(responseCode) ? SunatEstado.ACEPTADA : SunatEstado.RECHAZADA;
            result.sunatMensaje = acortar(description);
            result.sunatHash = hashValue;
            result.fechaEnvio = fechaEnvio;
            result.fechaRespuesta = LocalDateTime.now(ZONA_LIMA);
            logResultadoNota(tipoLog, result);
            boolean shouldSave = result.sunatEstado == SunatEstado.ACEPTADA || result.sunatEstado == SunatEstado.RECHAZADA;
            SunatEvidenceWriter.SaveResult saveResult = evidenceWriter.saveIfOutcomeWithResult(
                    traceId, flow, docId, shouldSave, signed.getXmlFirmado(), zipBytes, cdrZip, evidence);
            result.warning = applyEvidenceWarning(tipoLog, notaId, saveResult);
            if (isNotaCredito) {
                logNcSunat("respuesta", notaId, result.sunatEstado, startNs);
                logNcSunat("evidencia", notaId, result.sunatEstado, startNs);
            }
            return result;
        } catch (SunatSoapFaultException ex) {
            String fault = acortar(ex.getMessage());
            log.warn("[SUNAT][{}][RESPUESTA] status=FAULT code=SOAPFault message={} cdr=none",
                    tipoLog, fault);
            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = SunatEstado.RECHAZADA;
            result.sunatMensaje = fault;
            result.sunatHash = hashValue;
            result.fechaEnvio = fechaEnvio;
            result.fechaRespuesta = LocalDateTime.now(ZONA_LIMA);
            logResultadoNota(tipoLog, result);
            boolean shouldSave = result.sunatEstado == SunatEstado.ACEPTADA || result.sunatEstado == SunatEstado.RECHAZADA;
            SunatEvidenceWriter.SaveResult saveResult = evidenceWriter.saveIfOutcomeWithResult(
                    traceId, flow, docId, shouldSave,
                    signed != null ? signed.getXmlFirmado() : null, zipBytes, null, evidence);
            result.warning = applyEvidenceWarning(tipoLog, notaId, saveResult);
            if (isNotaCredito) {
                logNcSunat("respuesta", notaId, result.sunatEstado, startNs);
                logNcSunat("evidencia", notaId, result.sunatEstado, startNs);
            }
            return result;
        } catch (Exception ex) {
            String error = acortar(ex.getMessage());
            log.warn("[SUNAT][{}][RESPUESTA] status=ERROR code=SEND message={} cdr=none",
                    tipoLog, error);
            SunatNotaResultado result = new SunatNotaResultado();
            result.sunatEstado = SunatEstado.RECHAZADA;
            result.sunatMensaje = error != null ? error : "Error enviando a SUNAT";
            result.sunatHash = hashValue;
            result.fechaEnvio = fechaEnvio;
            result.fechaRespuesta = LocalDateTime.now(ZONA_LIMA);
            logResultadoNota(tipoLog, result);
            boolean shouldSave = result.sunatEstado == SunatEstado.ACEPTADA || result.sunatEstado == SunatEstado.RECHAZADA;
            SunatEvidenceWriter.SaveResult saveResult = evidenceWriter.saveIfOutcomeWithResult(
                    traceId, flow, docId, shouldSave,
                    signed != null ? signed.getXmlFirmado() : null, zipBytes, null, evidence);
            result.warning = applyEvidenceWarning(tipoLog, notaId, saveResult);
            if (isNotaCredito) {
                logNcSunat("respuesta", notaId, result.sunatEstado, startNs);
                logNcSunat("evidencia", notaId, result.sunatEstado, startNs);
            }
            return result;
        }
    }

    @Transactional(readOnly = true)
    public SunatEvidencePayload fetchNotaCreditoEvidence(Long id, EvidenceFile type, String traceId) {
        NotaCredito nota = notaCreditoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de crédito no encontrada"));
        String docId = evidenceKeyResolver.buildDocId("07", nota.getSerie(), nota.getCorrelativo());
        String key = resolveNotaEvidenceKey("nota-credito", type, docId);
        return evidenceWriter.fetchByKey(traceId, "nota-credito", key);
    }

    @Transactional(readOnly = true)
    public SunatEvidencePayload fetchNotaDebitoEvidence(Long id, EvidenceFile type, String traceId) {
        NotaDebito nota = notaDebitoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota de débito no encontrada"));
        String docId = evidenceKeyResolver.buildDocId("08", nota.getSerie(), nota.getCorrelativo());
        String key = resolveNotaEvidenceKey("nota-debito", type, docId);
        return evidenceWriter.fetchByKey(traceId, "nota-debito", key);
    }

    private String resolveNotaEvidenceKey(String flow, EvidenceFile type, String docId) {
        if (type == null) {
            return null;
        }
        switch (type) {
            case SIGNED_XML:
                return evidenceKeyResolver.buildSentXmlKey(flow, docId);
            case ZIP:
                return evidenceKeyResolver.buildSentZipKey(flow, docId);
            case CDR_ZIP:
                return evidenceKeyResolver.buildCdrZipKey(flow, docId);
            default:
                return null;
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

    private String buildNotaBaseName(String tipoDoc, String numero) {
        if (tipoDoc == null || tipoDoc.isBlank() || numero == null || numero.isBlank()) {
            return null;
        }
        String ruc = sunatProperties.getRuc();
        if (ruc == null || ruc.isBlank()) {
            return null;
        }
        return ruc + "-" + tipoDoc + "-" + numero;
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
                faltantes.add("sunat.cert-path");
            }
            if (sunatProperties.getCertPassword() == null || sunatProperties.getCertPassword().isBlank()) {
                faltantes.add("sunat.cert-password");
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
            if ("05".equals(actual.getMotivoCodigo()) && actual.getComprobanteVenta().getDetalles() != null) {
                actual.getComprobanteVenta().getDetalles().size();
            }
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
        validarEnvioPendienteCredito(nota);
        validarNumeracion(nota.getSerie(), nota.getCorrelativo());
        validarComprobanteReferencia(nota.getComprobanteVenta());
        validarNotaCreditoSoloFactura(nota.getComprobanteVenta());
        validarSerieNotaVsComprobante(nota, nota.getComprobanteVenta());
        validarMotivoCredito(nota.getMotivoCodigo(), nota.getMotivoDescripcion());
        validarTotalesNota(nota.getId(), nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        validarDetallesCredito(nota);
        validarNotaCreditoNoMonetaria(nota);
        validarAfectaStockCredito(nota);
    }

    private void validarNotaDebitoOrThrow(NotaDebito nota) {
        validarEstadoFlujo(nota.getEstado(), nota.getSunatEstado());
        validarEnvioPendienteDebito(nota);
        validarNumeracion(nota.getSerie(), nota.getCorrelativo());
        validarComprobanteReferencia(nota.getComprobanteVenta());
        validarMotivoDebito(nota.getMotivoCodigo(), nota.getMotivoDescripcion());
        validarTotalesNota(nota.getId(), nota.getSubtotal(), nota.getIgv(), nota.getTotal());
        validarDetallesDebito(nota);
    }

    private void validarEnvioPendienteCredito(NotaCredito nota) {
        if (nota == null) {
            return;
        }
        if (nota.getSunatEstado() == SunatEstado.PENDIENTE && nota.getFechaEnvioSunat() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota ya fue enviada y está pendiente de respuesta SUNAT");
        }
    }

    private void validarEnvioPendienteDebito(NotaDebito nota) {
        if (nota == null) {
            return;
        }
        if (nota.getSunatEstado() == SunatEstado.PENDIENTE && nota.getFechaEnvioSunat() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota ya fue enviada y está pendiente de respuesta SUNAT");
        }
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

    private void validarNumeracion(String serie, Integer correlativo) {
        if (serie == null || serie.isBlank() || correlativo == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La nota no está numerada. Debe emitirse primero.");
        }
        String trimmed = serie.trim();
        if (trimmed.length() != 4 || !trimmed.chars().allMatch(ch -> Character.isLetterOrDigit(ch))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Serie inválida para nota");
        }
        if (correlativo <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correlativo inválido para nota");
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

    private void validarNotaCreditoSoloFactura(ComprobanteVenta comp) {
        if (comp != null && comp.getTipo() == TipoComprobanteVenta.BOLETA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "SUNAT no acepta Nota de Crédito para Boleta en este flujo. Solo FACTURA.");
        }
    }

    private void validarSerieNotaVsComprobante(NotaCredito nota, ComprobanteVenta comp) {
        if (nota == null || comp == null) {
            return;
        }
        TipoComprobanteVenta serieTipo = SunatDocumentTypeResolver.resolveTipoFromSerie(nota.getSerie());
        TipoComprobanteVenta compTipo = comp.getTipo();
        if (serieTipo == null || compTipo == null) {
            return;
        }
        if (serieTipo != compTipo) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Inconsistencia: la nota está marcada como " + serieTipo + " pero el comprobante es " + compTipo + ".");
        }
    }

    private void validarMotivoCredito(String codigo, String descripcion) {
        if (codigo == null || codigo.isBlank() || descripcion == null || descripcion.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Falta motivo SUNAT (codigo/descripcion)");
        }
        if (MotivoNotaCredito.fromCodigo(codigo).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo SUNAT inválido");
        }
        String trimmedCodigo = codigo.trim();
        if ("08".equals(trimmedCodigo) && descripcion.trim().length() > 250) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "El mensaje de notificacion supera 250 caracteres");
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
        String motivoCodigo = nota.getMotivoCodigo();
        boolean permitirCero = "03".equals(motivoCodigo) || "08".equals(motivoCodigo);
        validarDetallesTotales(nota.getId(), detalles, nota.getSubtotal(), nota.getIgv(), nota.getTotal(), permitirCero);
    }

    private void validarNotaCreditoNoMonetaria(NotaCredito nota) {
        if (nota == null) {
            return;
        }
        String codigo = nota.getMotivoCodigo();
        if (!"03".equals(codigo) && !"08".equals(codigo)) {
            return;
        }
        BigDecimal subtotal = nota.getSubtotal();
        BigDecimal igv = nota.getIgv();
        BigDecimal total = nota.getTotal();
        if (subtotal == null || igv == null || total == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Totales incompletos");
        }
        if (subtotal.compareTo(BigDecimal.ZERO) != 0
                || igv.compareTo(BigDecimal.ZERO) != 0
                || total.compareTo(BigDecimal.ZERO) != 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Motivo " + codigo + " requiere totales en cero");
        }
        List<NotaCreditoDetalle> detalles = nota.getDetalles();
        if (detalles == null) {
            return;
        }
        for (NotaCreditoDetalle det : detalles) {
            if (det == null) {
                continue;
            }
            if (det.getSubtotalItem() == null || det.getIgvItem() == null || det.getTotalItem() == null) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con totales incompletos");
            }
            if (det.getSubtotalItem().compareTo(BigDecimal.ZERO) != 0
                    || det.getIgvItem().compareTo(BigDecimal.ZERO) != 0
                    || det.getTotalItem().compareTo(BigDecimal.ZERO) != 0) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Motivo " + codigo + " requiere detalles en cero");
            }
        }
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
        validarDetallesTotales(nota.getId(), detalles, nota.getSubtotal(), nota.getIgv(), nota.getTotal(), false);
    }

    private void validarDetallesTotales(Long notaId, List<? extends Object> detalles,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total, boolean permitirCero) {
        BigDecimal sumaSubtotal = BigDecimal.ZERO;
        BigDecimal sumaIgv = BigDecimal.ZERO;
        BigDecimal sumaTotal = BigDecimal.ZERO;
        for (Object item : detalles) {
            if (item instanceof NotaCreditoDetalle) {
                NotaCreditoDetalle det = (NotaCreditoDetalle) item;
                validarDetalleMontos(notaId, det.getSubtotalItem(), det.getIgvItem(), det.getTotalItem(), permitirCero);
                sumaSubtotal = sumaSubtotal.add(det.getSubtotalItem());
                sumaIgv = sumaIgv.add(det.getIgvItem());
                sumaTotal = sumaTotal.add(det.getTotalItem());
            } else if (item instanceof NotaDebitoDetalle) {
                NotaDebitoDetalle det = (NotaDebitoDetalle) item;
                validarDetalleMontos(notaId, det.getSubtotalItem(), det.getIgvItem(), det.getTotalItem(), permitirCero);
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

    private void validarDetalleMontos(Long notaId, BigDecimal subtotalItem, BigDecimal igvItem, BigDecimal totalItem,
            boolean permitirCero) {
        if (subtotalItem == null || igvItem == null || totalItem == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con totales incompletos");
        }
        validarMontoNoNegativo(notaId, "detalle.subtotal_item", subtotalItem);
        validarMontoNoNegativo(notaId, "detalle.igv_item", igvItem);
        validarMontoNoNegativo(notaId, "detalle.total_item", totalItem);
        if (!permitirCero && (subtotalItem.compareTo(BigDecimal.ZERO) <= 0 || totalItem.compareTo(BigDecimal.ZERO) <= 0)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con total inválido");
        }
        if (!equalWithTolerance(subtotalItem.add(igvItem), totalItem)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Detalle con totales inconsistentes");
        }
    }

    private void validarAfectaStockCredito(NotaCredito nota) {
        if (Boolean.TRUE.equals(nota.getAfectaStock())) {
            String codigo = nota.getMotivoCodigo();
            if (codigo == null || (!codigo.equals("01") && !codigo.equals("02")
                    && !codigo.equals("06") && !codigo.equals("07") && !codigo.equals("10"))) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo no permite afectar stock");
            }
            boolean requiereAlmacen = !("07".equals(codigo) && nota.getModo() == ModoNota.ITEM)
                    && !"01".equals(codigo) && !"02".equals(codigo);
            if (requiereAlmacen && (nota.getAlmacen() == null || nota.getAlmacen().getId() == null)) {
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
        Path dir = buildEvidenceDirPath(numero, evidence);
        if (dir == null) {
            return null;
        }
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

    private Path buildEvidenceDirPath(String numero, SunatProperties.EvidenceProperties evidence) {
        if (!shouldSaveEvidence(evidence, evidence != null && evidence.isEnabled())) {
            return null;
        }
        String carpeta = numero != null ? numero : "NO_NUMERO";
        return resolveEvidenceRoot(evidence).resolve(carpeta);
    }

    private Path resolveEvidencePathWithFallback(Path dir, String exactName, String startsWith, String endsWith) {
        if (dir == null || exactName == null) {
            return null;
        }
        Path exact = dir.resolve(exactName);
        if (Files.exists(exact)) {
            return exact;
        }
        return findLatestEvidence(dir, startsWith, endsWith);
    }

    private Path findLatestEvidence(Path dir, String startsWith, String endsWith) {
        if (dir == null || !Files.isDirectory(dir)) {
            return null;
        }
        try (var stream = Files.list(dir)) {
            return stream
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        return name.startsWith(startsWith) && name.endsWith(endsWith);
                    })
                    .max(Comparator.comparingLong(this::getLastModifiedMillis))
                    .orElse(null);
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo listar evidencias en {}: {}", dir, acortar(ex.getMessage()));
            return null;
        }
    }

    private long getLastModifiedMillis(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException ex) {
            return 0L;
        }
    }

    private void logSunatConfigSnapshot(String tipoLog, Long notaId) {
        String certPath = sunatProperties.getCertPath();
        String certPathValue = certPath != null && !certPath.isBlank() ? certPath.trim() : null;
        boolean certPathPresent = certPathValue != null && !certPathValue.isBlank();
        boolean certExists = false;
        boolean certReadable = false;
        if (certPathPresent) {
            if (certPathValue.startsWith("classpath:")) {
                String resourcePath = certPathValue.substring("classpath:".length());
                ClassPathResource resource = new ClassPathResource(resourcePath);
                certExists = resource.exists();
                certReadable = resource.exists();
            } else {
                try {
                    Path path = Path.of(certPathValue);
                    certExists = Files.exists(path);
                    certReadable = Files.isReadable(path);
                } catch (Exception ex) {
                    certExists = false;
                    certReadable = false;
                }
            }
        }
        boolean certPasswordSet = sunatProperties.getCertPassword() != null
                && !sunatProperties.getCertPassword().isBlank();

        log.info("[SUNAT][{}][CONFIG] notaId={} mock={} url={} ruc={} usuario={} certPath={} certExists={} certReadable={} certPasswordSet={}",
                tipoLog,
                notaId,
                sunatProperties.isMock(),
                sunatProperties.getUrl(),
                sunatProperties.getRuc(),
                sunatProperties.getUsuario(),
                certPathPresent ? certPathValue : "-",
                certExists,
                certReadable,
                certPasswordSet);

        String[] profiles = environment != null ? environment.getActiveProfiles() : new String[0];
        String profilesActive = environment != null ? environment.getProperty("spring.profiles.active") : null;
        String configLocation = environment != null ? environment.getProperty("spring.config.location") : null;
        String configImport = environment != null ? environment.getProperty("spring.config.import") : null;
        String envProfilesActive = System.getenv("SPRING_PROFILES_ACTIVE");
        boolean envCertPath = System.getenv("SUNAT_CERT_PATH") != null
                && !System.getenv("SUNAT_CERT_PATH").isBlank();
        boolean envCertPassword = System.getenv("SUNAT_CERT_PASSWORD") != null
                && !System.getenv("SUNAT_CERT_PASSWORD").isBlank();

        log.info("[SUNAT][{}][CONFIG_ENV] profiles={} spring.profiles.active={} env.SPRING_PROFILES_ACTIVE={} spring.config.location={} spring.config.import={} env.SUNAT_CERT_PATH.set={} env.SUNAT_CERT_PASSWORD.set={}",
                tipoLog,
                Arrays.toString(profiles),
                profilesActive,
                envProfilesActive,
                configLocation,
                configImport,
                envCertPath,
                envCertPassword);
    }

    private boolean shouldSaveEvidence(SunatProperties.EvidenceProperties evidence, boolean flag) {
        if (evidence == null || !evidence.isEnabled()) {
            return false;
        }
        return flag;
    }

    private boolean shouldSaveSoapEvidence(SunatProperties.EvidenceProperties evidence) {
        boolean debugEnabled = sunatProperties.getDebug() != null && sunatProperties.getDebug().isEnabled();
        return shouldSaveEvidence(evidence, debugEnabled);
    }

    private void saveSoapEvidence(Path dir, String baseName, String requestXml, String responseXml, String faultXml) {
        if (dir == null || baseName == null) {
            return;
        }
        String safeRequest = SunatSoapClient.sanitizeSoap(requestXml);
        if (safeRequest != null) {
            saveEvidenceText(dir, baseName + "-soap-request.xml", safeRequest);
        }
        if (faultXml != null) {
            saveEvidenceText(dir, baseName + "-soap-fault.xml", faultXml);
            return;
        }
        if (responseXml != null) {
            saveEvidenceText(dir, baseName + "-soap-response.xml", responseXml);
        }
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
            throw new IllegalStateException("No se encontró certificado PFX en sunat.cert-path");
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
        throw new IllegalStateException("No se encontró certificado PFX en sunat.cert-path");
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

    private boolean isZipMagic(byte[] data) {
        if (data == null || data.length < 2) {
            return false;
        }
        return data[0] == 'P' && data[1] == 'K';
    }

    private String hexSnippet(byte[] data, int maxBytes) {
        if (data == null || data.length == 0 || maxBytes <= 0) {
            return "";
        }
        int len = Math.min(data.length, maxBytes);
        StringBuilder sb = new StringBuilder(len * 2);
        for (int i = 0; i < len; i++) {
            sb.append(String.format("%02X", data[i]));
        }
        return sb.toString();
    }

    private String textSnippet(byte[] data, int maxChars) {
        if (data == null || data.length == 0 || maxChars <= 0) {
            return "";
        }
        String text = new String(data, java.nio.charset.StandardCharsets.UTF_8);
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() > maxChars ? clean.substring(0, maxChars) : clean;
    }

    private String joinEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return "-";
        }
        return String.join(",", entries);
    }

    private String resolveHash(XmlSigner.SignedXmlResult signed) {
        if (signed == null) {
            return null;
        }
        String value = signed.getSignatureValue();
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.toLowerCase().contains("soapfault")) {
            return null;
        }
        return trimmed;
    }

    private void logResultadoNota(String tipoLog, SunatNotaResultado result) {
        if (result == null) {
            return;
        }
        int hashLen = result.sunatHash != null ? result.sunatHash.length() : 0;
        int msgLen = result.sunatMensaje != null ? result.sunatMensaje.length() : 0;
        log.info("[SUNAT][{}][RESULT] estado={} hash.len={} msg.len={}",
                tipoLog, result.sunatEstado, hashLen, msgLen);
    }

    private SunatDocumentTypeResolver.ResolvedDocumentType validarTipoDocumentoReferencia(Long notaId,
            ComprobanteVenta comprobante) {
        SunatDocumentTypeResolver.ResolvedDocumentType resolved = SunatDocumentTypeResolver.resolve(comprobante);
        if (!resolved.isResolved()) {
            logDocumentoReferencia(notaId, comprobante, resolved);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pudo determinar el tipo del comprobante referenciado (FACTURA/BOLETA)");
        }
        if (!resolved.isConsistent()) {
            logDocumentoReferencia(notaId, comprobante, resolved);
            String tipo = resolved.getTipo() != null ? resolved.getTipo().name() : "-";
            String serie = comprobante != null ? comprobante.getSerie() : "-";
            String serieInferida = resolved.getTipoSerie() != null ? resolved.getTipoSerie().name() : "-";
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Inconsistencia comprobante referenciado: tipo=" + tipo
                            + " serie=" + serie
                            + " serieTipo=" + serieInferida);
        }
        return resolved;
    }

    private void logNcPreXml(NotaCredito nota,
            ComprobanteVenta comprobante,
            SunatDocumentTypeResolver.ResolvedDocumentType resolved) {
        if (nota == null || comprobante == null) {
            return;
        }
        String docTypeCode = resolved != null ? resolved.getDocumentTypeCode() : null;
        log.info("[NC_SUNAT] paso=pre_xml ncId={} compId={} compTipo={} compSerie={} compNumero={} docTypeCode={}",
                nota.getId(),
                comprobante.getId(),
                comprobante.getTipo() != null ? comprobante.getTipo().name() : null,
                comprobante.getSerie(),
                comprobante.getNumero(),
                docTypeCode);
    }

    private void logDocumentoReferencia(Long notaId,
            ComprobanteVenta comprobante,
            SunatDocumentTypeResolver.ResolvedDocumentType resolved) {
        if (resolved == null || comprobante == null) {
            return;
        }
        log.info("[NC_SUNAT] paso=docref ncId={} compId={} compTipo={} compSerie={} docTypeCode={} source={} serieTipo={}",
                notaId,
                comprobante.getId(),
                resolved.getTipo() != null ? resolved.getTipo().name() : null,
                comprobante.getSerie(),
                resolved.getDocumentTypeCode(),
                resolved.getSource(),
                resolved.getTipoSerie() != null ? resolved.getTipoSerie().name() : null);
    }

    private void logNcSunat(String paso, Long notaId, SunatEstado estado, long startNs) {
        long ms = elapsedMs(startNs);
        log.info("[NC_SUNAT] paso={} ncId={} estado={} ms={}", paso, notaId, estado, ms);
    }

    private long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000L;
    }

    private String buildEvidenceWarning(SunatEvidenceWriter.SaveResult result) {
        if (result == null || !result.hasErrors()) {
            return null;
        }
        String detail = String.join("; ", result.getErrors());
        return acortar("Evidencia SUNAT no guardada en S3: " + detail);
    }

    private String applyEvidenceWarning(String tipoLog, Long notaId, SunatEvidenceWriter.SaveResult result) {
        String warning = buildEvidenceWarning(result);
        if (warning != null) {
            log.warn("[SUNAT_EVIDENCE_WARNING] tipo={} notaId={} warning={}", tipoLog, notaId, warning);
        }
        return warning;
    }

    public static class SunatNotaResultado {
        private SunatEstado sunatEstado;
        private String sunatMensaje;
        private String sunatHash;
        private String sunatTicket;
        private String warning;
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

        public String getWarning() {
            return warning;
        }

        public LocalDateTime getFechaEnvio() {
            return fechaEnvio;
        }

        public LocalDateTime getFechaRespuesta() {
            return fechaRespuesta;
        }
    }

    public enum EvidenceFile {
        SIGNED_XML,
        ZIP,
        CDR_ZIP
    }
}
