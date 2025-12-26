package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.dto.sunat.ComprobanteSunatResponse;
import com.factura.sistemafactura.dto.sunat.SunatDebugResponse;
import com.factura.sistemafactura.dto.sunat.SunatUblView;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVentaDetalle;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.service.ubigeo.UbigeoResolverService;
import com.factura.sistemafactura.sunat.util.CdrParser;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.sunat.client.SunatSoapClient;
import com.factura.sistemafactura.sunat.client.SunatSoapFaultException;
import com.factura.sistemafactura.sunat.builder.UblInvoiceXmlBuilder;
import com.factura.sistemafactura.sunat.util.UblInvoiceXmlParser;
import com.factura.sistemafactura.sunat.util.XmlSigner;
import com.factura.sistemafactura.sunat.util.ZipUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.NoSuchFileException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.xml.sax.InputSource;

@Service
public class ComprobanteSunatService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Logger log = LoggerFactory.getLogger(ComprobanteSunatService.class);
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal IGV_FACTOR = new BigDecimal("1.18");
    private static final BigDecimal IGV_RATE = new BigDecimal("0.18");

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UbigeoResolverService ubigeoResolverService;
    private final UblInvoiceXmlBuilder xmlBuilder;
    private final UblInvoiceXmlParser ublParser;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;
    private final ObjectMapper objectMapper;
    public ComprobanteSunatService(ComprobanteVentaRepository comprobanteVentaRepository,
                                   SunatProperties sunatProperties,
                                   EmisorProperties emisorProperties,
                                   UbigeoResolverService ubigeoResolverService,
                                   ObjectMapper objectMapper) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.ubigeoResolverService = ubigeoResolverService;
        this.xmlBuilder = new UblInvoiceXmlBuilder(emisorProperties);
        this.ublParser = new UblInvoiceXmlParser();
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.cdrParser = new CdrParser();
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ComprobanteSunatResponse enviarSunat(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("El comprobante debe estar EMITIDA");
        }
        if (comp.getSerie() == null || comp.getCorrelativo() == null) {
            throw new IllegalStateException("El comprobante no tiene numeración");
        }
        if (comp.getSunatEstado() == null) {
            comp.setSunatEstado(SunatEstado.PENDIENTE);
        }
        String receptorError = null;
        AddressInfo receptorAddress = null;
        try {
            receptorAddress = ubigeoResolverService.resolveReceptorFromComprobante(comp);
        } catch (IllegalStateException ex) {
            receptorError = ex.getMessage();
        }
        List<String> faltantes = validarDatosSunat(comp, receptorError);
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Datos incompletos para SUNAT: " + String.join(", ", faltantes));
        }
        validarCreditoSunatOrThrow(comp);

        logEnvioSunat(comp);
        log.info("[SUNAT_EMITIR] compId={} numero={} endpoint={}", comp.getId(), comp.getNumero(), sunatProperties.getUrl());
        String baseName = buildBaseName(comp);
        logSunatPayload(comp, baseName, null, false);
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        Path evidenceDir = resolveEvidenceDir(comp, evidence);
        String certPathResolved = null;
        if (!sunatProperties.isMock()) {
            certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        }
        comp.setFechaEnvioSunat(LocalDateTime.now(ZONA_LIMA));
        comprobanteVentaRepository.save(comp);

        String baseNameResolved = baseName != null ? baseName : buildBaseName(comp);
        try {
            validarTotalesPersistidosSunat(comp);
            logLineasAudit(comp);
            String xml = xmlBuilder.buildInvoiceXml(comp, receptorAddress);
            logXmlDebug("XML sin firmar", xml);
            if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveUnsigned())) {
                saveEvidenceText(evidenceDir, baseName + ".xml", xml);
            }
            XmlSigner.SignedXmlResult signed = buildSignedXml(xml, certPathResolved);
            logXmlDebug("XML firmado", signed.getXmlFirmado());
            if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveSigned())) {
                saveEvidenceText(evidenceDir, baseName + "-signed.xml", signed.getXmlFirmado());
            }

            logSunatPayload(comp, baseNameResolved, signed.getSignatureValue(), true);
            byte[] zipBytes = zipUtil.zip(baseNameResolved + ".xml", signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if (shouldSaveEvidence(evidence, evidence != null && evidence.isSaveZip())) {
                saveEvidenceBytes(evidenceDir, baseNameResolved + ".zip", zipBytes);
            }
            if (sunatProperties.isMock()) {
                comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
                comp.setSunatHash(signed.getSignatureValue() != null ? signed.getSignatureValue() : "MOCK");
                comp.setSunatTicket(null);
                comp.setSunatMensaje("Simulado");
                comp.setSunatEstado(SunatEstado.ACEPTADA);
                log.info("[SUNAT][RESPUESTA] status=MOCK code=0 message=Simulado cdr=none");
                ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
                return mapearRespuesta(guardado);
            }

            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            SunatSoapClient.SoapResult soapResult = soapClient.sendBillWithTrace(
                    sunatProperties.getUrl(),
                    username,
                    sunatProperties.getClave(),
                    baseNameResolved + ".zip",
                    zipBytes);
            if (shouldSaveSoapEvidence(evidence)) {
                saveSoapEvidence(evidenceDir, baseNameResolved, soapResult.getRequestXml(),
                        soapResult.getResponseXml(), null);
            }
            String ticket = extraerTicketDesdeSoap(soapResult.getResponseXml());
            byte[] cdrZip = soapResult.getCdrZip();

            String responseCode = null;
            String description = null;
            if (cdrZip != null && cdrZip.length > 0) {
                String cdrBase = "R-" + baseNameResolved;
                boolean saveCdr = shouldSaveEvidence(evidence, evidence != null && evidence.isSaveCdr());
                if (!isZipMagic(cdrZip)) {
                    if (saveCdr) {
                        saveEvidenceBytes(evidenceDir, cdrBase + ".bin", cdrZip);
                    }
                    String hex = hexSnippet(cdrZip, 200);
                    String text = textSnippet(cdrZip, 200);
                    description = "CDR no es ZIP";
                    log.warn("[SUNAT][CDR] zip.size={} magic=NO hex={} text={}", cdrZip.length, hex, text);
                    String cdrPath = evidenceDir != null ? evidenceDir.resolve(cdrBase + ".bin").toString() : "none";
                    log.info("[SUNAT][RESPUESTA] status=ERROR code=CDR message={} cdr={}",
                            acortar(description),
                            cdrPath);
                } else {
                    if (saveCdr) {
                        saveEvidenceBytes(evidenceDir, cdrBase + ".zip", cdrZip);
                    }
                    CdrParser.ZipExtraction extraction = cdrParser.extractXmlFromZip(cdrZip);
                    List<String> entries = extraction.getEntries();
                    String entriesJoined = joinEntries(entries);
                    byte[] cdrXml = extraction.getXmlBytes();
                    if (cdrXml == null || cdrXml.length == 0) {
                        description = "CDR XML vacio";
                        log.warn("[SUNAT][CDR] zip.size={} entries={} xml.size=0", cdrZip.length, entriesJoined);
                        String cdrPath = evidenceDir != null ? evidenceDir.resolve(cdrBase + ".zip").toString() : "none";
                        log.info("[SUNAT][RESPUESTA] status=ERROR code=CDR message={} cdr={}",
                                acortar(description),
                                cdrPath);
                    } else {
                        if (saveCdr) {
                            saveEvidenceBytes(evidenceDir, cdrBase + ".xml", cdrXml);
                        }
                        try {
                            CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                            responseCode = cdr.getResponseCode();
                            description = cdr.getDescription();
                            log.info("[SUNAT][CDR] zip.size={} entries={} xml.size={} xml.name={}",
                                    cdrZip.length,
                                    entriesJoined,
                                    cdrXml.length,
                                    extraction.getXmlEntryName());
                            String cdrPath = evidenceDir != null ? evidenceDir.resolve(cdrBase + ".zip").toString() : "none";
                            log.info("[SUNAT][RESPUESTA] status={} code={} message={} cdr={}",
                                    esAceptado(responseCode) ? "ACEPTADA" : "RECHAZADA",
                                    responseCode,
                                    acortar(description),
                                    cdrPath);
                        } catch (IllegalStateException ex) {
                            description = "No se pudo parsear CDR";
                            log.warn("[SUNAT][CDR] Parse error xml.size={} entries={} snippet={}",
                                    cdrXml.length,
                                    entriesJoined,
                                    textSnippet(cdrXml, 200));
                            String cdrPath = evidenceDir != null ? evidenceDir.resolve(cdrBase + ".zip").toString() : "none";
                            log.info("[SUNAT][RESPUESTA] status=ERROR code=CDR message={} cdr={}",
                                    acortar(description),
                                    cdrPath);
                        }
                    }
                }
            } else {
                description = "SIN_CDR (sin applicationResponse)";
                log.info("[SUNAT][RESPUESTA] status=SIN_CDR code={} message={} cdr=none",
                        responseCode,
                        acortar(description));
            }
            comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
            comp.setSunatHash(signed.getSignatureValue());
            comp.setSunatTicket(ticket != null && !ticket.isBlank() ? ticket : null);
            comp.setSunatMensaje(acortar(description));
            comp.setSunatEstado(esAceptado(responseCode) ? SunatEstado.ACEPTADA : SunatEstado.RECHAZADA);
            log.info("[SUNAT_EMITIR_RESP] compId={} status={} ticket={} hash={} mensaje={}",
                    comp.getId(),
                    comp.getSunatEstado(),
                    comp.getSunatTicket(),
                    comp.getSunatHash(),
                    acortar(description));
        } catch (SunatSoapFaultException ex) {
            String fault = acortar(ex.getMessage());
            if (shouldSaveSoapEvidence(evidence)) {
                saveSoapEvidence(evidenceDir, baseNameResolved, ex.getRequestXml(),
                        ex.getResponseXml(), ex.getResponseXml());
            }
            log.warn("SUNAT SOAPFault: {}", fault);
            log.info("[SUNAT][RESPUESTA] status=FAULT code=SOAPFault message={} cdr=none", fault);
            registrarErrorSunat(comp, "SOAPFault SUNAT: " + fault);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SOAPFault SUNAT: " + fault);
        } catch (IllegalStateException ex) {
            if (esErrorCertificado(ex)) {
                log.error("Error cargando certificado PFX");
                registrarErrorSunat(comp, "No se pudo cargar certificado");
                log.info("[SUNAT][RESPUESTA] status=ERROR code=CERT message=No se pudo cargar certificado cdr=none");
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo cargar certificado");
            }
            if (esErrorFirmado(ex)) {
                log.error("Error firmando XML");
                registrarErrorSunat(comp, "Error al firmar XML");
                log.info("[SUNAT][RESPUESTA] status=ERROR code=SIGN message=Error al firmar XML cdr=none");
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al firmar XML");
            }
            log.error("Error procesando SUNAT: {}", ex.getMessage());
            registrarErrorSunat(comp, "Error procesando SUNAT");
            log.info("[SUNAT][RESPUESTA] status=ERROR code=PROCESS message={} cdr=none", acortar(ex.getMessage()));
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error procesando SUNAT");
        } catch (Exception ex) {
            if (esTimeout(ex)) {
                log.warn("Timeout conectando a SUNAT");
                registrarErrorSunat(comp, "Timeout conectando a SUNAT");
                log.info("[SUNAT][RESPUESTA] status=ERROR code=TIMEOUT message=Timeout conectando a SUNAT cdr=none");
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Timeout conectando a SUNAT");
            }
            log.error("Error enviando SUNAT: {}", ex.getMessage());
            registrarErrorSunat(comp, "Error enviando a SUNAT");
            log.info("[SUNAT][RESPUESTA] status=ERROR code=SEND message={} cdr=none", acortar(ex.getMessage()));
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error enviando a SUNAT");
        }

        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
        return mapearRespuesta(guardado);
    }

    private String extraerTicketDesdeSoap(String responseXml) {
        if (responseXml == null || responseXml.isBlank()) {
            return null;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            org.w3c.dom.Document doc = factory.newDocumentBuilder()
                    .parse(new InputSource(new StringReader(responseXml)));
            org.w3c.dom.NodeList nodes = doc.getElementsByTagNameNS("*", "ticket");
            if (nodes != null && nodes.getLength() > 0) {
                String value = nodes.item(0).getTextContent();
                return value != null ? value.trim() : null;
            }
        } catch (Exception ex) {
            log.debug("[SUNAT] No se pudo parsear ticket en SOAP response: {}", acortar(ex.getMessage()));
        }
        return null;
    }

    @Transactional(readOnly = true)
    public SunatDebugResponse obtenerSunatDebug(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        String baseName = buildBaseName(comp);
        SunatDebugResponse response = new SunatDebugResponse();
        Path evidenceDir = buildEvidenceDirPath(comp, evidence);

        Path signedXmlPath = baseName != null ? resolveEvidencePath(evidenceDir, baseName + "-signed.xml") : null;
        String ublSource = null;
        if (signedXmlPath != null) {
            String signedXml = readFileSafe(signedXmlPath);
            response.setUbl(ublParser.parse(signedXml));
            ublSource = "SIGNED_XML";
        }

        if (evidence != null && evidence.isEnabled() && evidence.isSaveUnsigned()) {
            Path unsignedXmlPath = baseName != null ? resolveEvidencePath(evidenceDir, baseName + ".xml") : null;
            if (unsignedXmlPath != null) {
                String unsignedXml = readFileSafe(unsignedXmlPath);
                if (response.getUbl() == null) {
                    response.setUbl(ublParser.parse(unsignedXml));
                    ublSource = "UNSIGNED_XML";
                }
            }
        }

        if (response.getUbl() == null) {
            Path zipPath = baseName != null ? resolveEvidencePath(evidenceDir, baseName + ".zip") : null;
            if (zipPath != null) {
                String xml = readXmlFromZip(zipPath);
                response.setUbl(ublParser.parse(xml));
                if (response.getUbl() != null) {
                    ublSource = "ZIP_XML";
                }
            }
        }
        if (response.getUbl() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay UBL guardado para este comprobante");
        }
        response.setSource(ublSource);
        validarUblMontosPresentes(response.getUbl(), comp.getId());
        log.info("[SUNAT_VIEW_FROM_UBL_ONLY] comprobanteId={} source={}", comp.getId(), ublSource);

        return response;
    }

    private String readXmlFromZip(Path zipPath) {
        if (zipPath == null) {
            return null;
        }
        try {
            byte[] zipBytes = Files.readAllBytes(zipPath);
            byte[] xmlBytes = zipUtil.unzipFirst(zipBytes);
            return xmlBytes != null ? new String(xmlBytes, java.nio.charset.StandardCharsets.UTF_8) : null;
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo leer XML desde ZIP {}: {}", zipPath, acortar(ex.getMessage()));
            return null;
        } catch (Exception ex) {
            log.warn("[SUNAT] No se pudo extraer XML desde ZIP {}: {}", zipPath, acortar(ex.getMessage()));
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Path resolveEvidenceFile(Long id, EvidenceFile type) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        Path evidenceDir = buildEvidenceDirPath(comp, evidence);
        String baseName = buildBaseName(comp);
        if (baseName == null || evidenceDir == null) {
            return null;
        }
        switch (type) {
            case SIGNED_XML:
                return resolveEvidencePath(evidenceDir, baseName + "-signed.xml");
            case ZIP:
                return resolveEvidencePath(evidenceDir, baseName + ".zip");
            case CDR_ZIP:
                return resolveEvidencePath(evidenceDir, "R-" + baseName + ".zip");
            default:
                return null;
        }
    }

    private void logEnvioSunat(ComprobanteVenta comp) {
        String tipo = comp.getTipo() != null ? comp.getTipo().name() : "N/A";
        String formaPago = comp.getFormaPago() != null ? comp.getFormaPago().name() : "N/A";
        log.info("[SUNAT] Enviando comprobante ID={} TIPO={} FORMA_PAGO={}", comp.getId(), tipo, formaPago);
        log.info("[SUNAT] Totales -> Subtotal={} IGV={} Total={}",
                formatAmountForLog(comp.getSubtotal()),
                formatAmountForLog(comp.getIgv()),
                formatAmountForLog(comp.getTotal()));

        if (comp.getFormaPago() == FormaPagoComprobante.CREDITO) {
            log.info("[SUNAT] Crédito detectado");
            log.info("[SUNAT] Cuotas={} | Primer vencimiento={} | Frecuencia días={}",
                    comp.getCuotas(),
                    comp.getFechaVencimiento(),
                    comp.getFrecuenciaDias());
        }
    }

    private void validarUblMontosPresentes(SunatUblView ubl, Long comprobanteId) {
        if (ubl == null) {
            return;
        }
        int missing = 0;
        SunatUblView.Totals totals = ubl.getTotals();
        if (totals == null || totals.getLineExtensionAmount() == null) {
            missing++;
        }
        if (totals == null || totals.getTaxAmount() == null) {
            missing++;
        }
        if (totals == null || totals.getPayableAmount() == null) {
            missing++;
        }
        if (ubl.getItems() != null) {
            for (SunatUblView.Item item : ubl.getItems()) {
                if (item.getLineExtensionAmount() == null) {
                    missing++;
                }
                if (item.getTaxAmount() == null) {
                    missing++;
                }
            }
        }
        if (missing > 0) {
            log.warn("[SUNAT_VIEW_FROM_UBL_ONLY] comprobanteId={} missingAmounts={}", comprobanteId, missing);
        }
    }

    private void logSunatPayload(ComprobanteVenta comp, String baseName, String signatureValue, boolean firmado) {
        SunatDebugPayload payload = buildDebugPayload(comp, baseName, signatureValue);
        String json = safeToJson(maskPayloadForLog(payload));
        if (firmado) {
            log.info("[SUNAT][PAYLOAD-FIRMADO] {}", json);
        } else {
            log.info("[SUNAT][PAYLOAD] {}", json);
        }
    }

    private SunatDebugPayload buildDebugPayload(ComprobanteVenta comp, String baseName, String signatureValue) {
        SunatDebugPayload payload = new SunatDebugPayload();
        payload.tipoComprobante = resolveTipoDoc(comp);
        payload.serie = comp.getSerie();
        payload.correlativo = comp.getCorrelativo();
        payload.rucEmisor = emisorProperties.getRuc();
        payload.clienteDocTipo = comp.getReceptorTipoDoc();
        payload.clienteDocNro = comp.getReceptorNumDoc();
        payload.fechaEmision = resolveIssueDateTime(comp);
        payload.moneda = "PEN";
        TotalesDetalle totals = sumarTotalesDetalle(comp);
        payload.totalGravada = totals.subtotal;
        payload.totalIgv = totals.igv;
        payload.totalTotal = totals.total;
        logTotalesDiferencia(comp, totals);
        payload.formaPago = comp.getFormaPago() != null ? comp.getFormaPago().name() : null;
        payload.direccion = comp.getDireccion();
        payload.cuotas = buildCuotasDebug(comp);
        payload.detalleItems = buildItemsDebug(comp);
        payload.hashFirma = signatureValue;
        payload.nombreArchivo = baseName != null ? baseName + ".zip" : null;
        payload.ticket = null;
        return payload;
    }

    private SunatDebugPayload maskPayloadForLog(SunatDebugPayload payload) {
        if (payload == null) {
            return null;
        }
        SunatDebugPayload masked = new SunatDebugPayload();
        masked.tipoComprobante = payload.tipoComprobante;
        masked.serie = payload.serie;
        masked.correlativo = payload.correlativo;
        masked.rucEmisor = payload.rucEmisor;
        masked.clienteDocTipo = payload.clienteDocTipo;
        masked.clienteDocNro = maskDocNumber(payload.clienteDocNro);
        masked.fechaEmision = payload.fechaEmision;
        masked.moneda = payload.moneda;
        masked.totalGravada = payload.totalGravada;
        masked.totalIgv = payload.totalIgv;
        masked.totalTotal = payload.totalTotal;
        masked.formaPago = payload.formaPago;
        masked.direccion = maskAddress(payload.direccion);
        masked.cuotas = payload.cuotas;
        masked.detalleItems = payload.detalleItems;
        masked.hashFirma = payload.hashFirma;
        masked.nombreArchivo = payload.nombreArchivo;
        masked.ticket = payload.ticket;
        return masked;
    }

    private Map<String, Object> buildMaskedPayloadMap(ComprobanteVenta comp, String baseName, String signatureValue) {
        SunatDebugPayload payload = buildDebugPayload(comp, baseName, signatureValue);
        SunatDebugPayload masked = maskPayloadForLog(payload);
        return objectMapper.convertValue(masked, new TypeReference<Map<String, Object>>() {});
    }

    private List<SunatCuotaDebug> buildCuotasDebug(ComprobanteVenta comp) {
        if (comp.getFormaPago() != FormaPagoComprobante.CREDITO) {
            return List.of();
        }
        int count = comp.getCuotas() != null ? comp.getCuotas() : 0;
        int daysBetween = comp.getFrecuenciaDias() != null ? comp.getFrecuenciaDias() : 0;
        LocalDate firstDueDate = comp.getFechaVencimiento();
        BigDecimal total = comp.getTotal() != null ? comp.getTotal() : BigDecimal.ZERO;
        if (count <= 0 || firstDueDate == null || total.signum() <= 0) {
            return List.of();
        }
        BigDecimal base = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
        BigDecimal sum = BigDecimal.ZERO;
        List<SunatCuotaDebug> cuotas = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            BigDecimal amount = (i == count) ? total.subtract(sum) : base;
            sum = sum.add(amount);
            LocalDate dueDate = i == 1 ? firstDueDate : firstDueDate.plusDays((long) daysBetween * (i - 1));
            SunatCuotaDebug cuota = new SunatCuotaDebug();
            cuota.nro = i;
            cuota.fechaVencimiento = dueDate;
            cuota.monto = amount;
            cuotas.add(cuota);
        }
        return cuotas;
    }

    private List<SunatItemDebug> buildItemsDebug(ComprobanteVenta comp) {
        if (comp.getDetalles() == null) {
            return List.of();
        }
        List<SunatItemDebug> items = new ArrayList<>();
        for (var det : comp.getDetalles()) {
            SunatItemDebug item = new SunatItemDebug();
            item.sku = det.getProducto() != null ? det.getProducto().getCodigoInventario() : null;
            item.descripcion = det.getProducto() != null ? det.getProducto().getNombre() : null;
            item.cantidad = det.getCantidad();
            BigDecimal totalItem = det.getTotalItem() != null ? det.getTotalItem() : det.getTotal();
            BigDecimal subtotalItem = det.getSubtotalItem();
            BigDecimal igvItem = det.getIgvItem();
            item.precioUnit = det.getPrecioUnitario();
            item.subtotalItem = subtotalItem;
            item.igvItem = igvItem;
            item.totalItem = totalItem;
            item.valorUnit = resolveValorUnitario(subtotalItem, det.getCantidad());
            item.igvUnit = resolveValorUnitario(igvItem, det.getCantidad());
            items.add(item);
        }
        return items;
    }

    private TotalesDetalle sumarTotalesDetalle(ComprobanteVenta comp) {
        BigDecimal subtotal = ZERO;
        BigDecimal igv = ZERO;
        BigDecimal total = ZERO;
        if (comp == null || comp.getDetalles() == null) {
            return new TotalesDetalle(subtotal, igv, total);
        }
        for (var det : comp.getDetalles()) {
            BigDecimal totalItem = det.getTotalItem();
            BigDecimal subtotalItem = det.getSubtotalItem();
            BigDecimal igvItem = det.getIgvItem();
            subtotal = subtotal.add(subtotalItem != null ? subtotalItem : ZERO);
            igv = igv.add(igvItem != null ? igvItem : ZERO);
            total = total.add(totalItem != null ? totalItem : ZERO);
        }
        return new TotalesDetalle(
                subtotal.setScale(2, RoundingMode.HALF_UP),
                igv.setScale(2, RoundingMode.HALF_UP),
                total.setScale(2, RoundingMode.HALF_UP)
        );
    }

    private BigDecimal resolveValorUnitario(BigDecimal total, Integer cantidad) {
        if (total == null || cantidad == null || cantidad <= 0) {
            return null;
        }
        return total.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);
    }

    private void logLineasAudit(ComprobanteVenta comp) {
        if (comp == null || comp.getDetalles() == null || comp.getDetalles().isEmpty()) {
            return;
        }
        boolean debugEnabled = sunatProperties.getDebug() != null && sunatProperties.getDebug().isEnabled();
        if (!debugEnabled) {
            return;
        }
        int idx = 1;
        for (ComprobanteVentaDetalle det : comp.getDetalles()) {
            int cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
            BigDecimal lineExt = det.getSubtotalItem() != null ? det.getSubtotalItem() : ZERO;
            BigDecimal valorUnit = cantidad > 0
                    ? lineExt.divide(BigDecimal.valueOf(cantidad), 6, RoundingMode.HALF_UP)
                    : ZERO;
            BigDecimal unitConIgv = valorUnit.multiply(IGV_FACTOR).setScale(2, RoundingMode.HALF_UP);
            BigDecimal igvLinea = lineExt.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
            BigDecimal diffUnit = safeDiff(det.getPrecioUnitario(), unitConIgv);
            BigDecimal diffIgv = safeDiff(det.getIgvItem(), igvLinea);
            log.info("[SUNAT][LINEA] idx={} sku={} qty={} lineExt={} unitSinIgv={} unitConIgv={} igvLinea={} diffUnitConIgv={} diffIgv={}",
                    idx++,
                    det.getProducto() != null ? det.getProducto().getCodigoInventario() : "-",
                    cantidad,
                    formatAmountForLog(lineExt),
                    formatAmountForLog(valorUnit),
                    formatAmountForLog(unitConIgv),
                    formatAmountForLog(igvLinea),
                    diffUnit,
                    diffIgv);
        }
    }

    private BigDecimal safeDiff(BigDecimal actual, BigDecimal expected) {
        BigDecimal a = actual != null ? actual : ZERO;
        BigDecimal e = expected != null ? expected : ZERO;
        return a.subtract(e).setScale(2, RoundingMode.HALF_UP);
    }

    private void validarTotalesPersistidosSunat(ComprobanteVenta comp) {
        if (comp == null || comp.getDetalles() == null || comp.getDetalles().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Comprobante sin detalle para SUNAT");
        }
        BigDecimal subtotal = ZERO;
        BigDecimal igv = ZERO;
        BigDecimal total = ZERO;
        for (var det : comp.getDetalles()) {
            if (det.getSubtotalItem() == null || det.getIgvItem() == null || det.getTotalItem() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Detalle incompleto para SUNAT (subtotal/igv/total)");
            }
            subtotal = subtotal.add(det.getSubtotalItem());
            igv = igv.add(det.getIgvItem());
            total = total.add(det.getTotalItem());
        }
        if (comp.getSubtotal() == null || comp.getIgv() == null || comp.getTotal() == null) {
            log.info("[SUNAT][DEV] Totales previos XML compId={} subtotal={} igv={} total={} sumSub={} sumIgv={} sumTotal={}",
                    comp.getId(), comp.getSubtotal(), comp.getIgv(), comp.getTotal(), subtotal, igv, total);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cabecera incompleta para SUNAT (subtotal/igv/total)");
        }
        BigDecimal diffSub = comp.getSubtotal() != null ? comp.getSubtotal().subtract(subtotal).abs() : ZERO;
        BigDecimal diffIgv = comp.getIgv() != null ? comp.getIgv().subtract(igv).abs() : ZERO;
        BigDecimal diffTot = comp.getTotal() != null ? comp.getTotal().subtract(total).abs() : ZERO;
        log.info("[SUNAT][DEV] Totales previos XML compId={} subtotal={} igv={} total={} sumSub={} sumIgv={} sumTotal={}",
                comp.getId(), comp.getSubtotal(), comp.getIgv(), comp.getTotal(), subtotal, igv, total);
        if (diffSub.compareTo(new BigDecimal("0.01")) > 0
                || diffIgv.compareTo(new BigDecimal("0.01")) > 0
                || diffTot.compareTo(new BigDecimal("0.01")) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Totales no cuadran con detalle persistido");
        }
    }

    private void logTotalesDiferencia(ComprobanteVenta comp, TotalesDetalle totals) {
        if (!log.isDebugEnabled() || comp == null || totals == null) {
            return;
        }
        BigDecimal compTotal = comp.getTotal() != null ? comp.getTotal() : ZERO;
        BigDecimal compIgv = comp.getIgv() != null ? comp.getIgv() : ZERO;
        BigDecimal compSub = comp.getSubtotal() != null ? comp.getSubtotal() : ZERO;
        boolean diff = compTotal.subtract(totals.total).abs().compareTo(new BigDecimal("0.01")) > 0
                || compIgv.subtract(totals.igv).abs().compareTo(new BigDecimal("0.01")) > 0
                || compSub.subtract(totals.subtotal).abs().compareTo(new BigDecimal("0.01")) > 0;
        if (diff) {
            log.debug("[SUNAT] Totales cabecera vs detalle difieren. compId={}, cabecera(SUB={}, IGV={}, TOT={}), detalle(SUB={}, IGV={}, TOT={})",
                    comp.getId(), compSub, compIgv, compTotal, totals.subtotal, totals.igv, totals.total);
        }
    }

    private static final class TotalesDetalle {
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;

        private TotalesDetalle(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
        }
    }

    private String safeToJson(Object payload) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        } catch (Exception ex) {
            return "{\"error\":\"No se pudo serializar payload\",\"detail\":\"" + acortar(ex.getMessage()) + "\"}";
        }
    }

    private void logXmlDebug(String label, String xml) {
        if (log.isDebugEnabled()) {
            log.debug("[SUNAT][{}] {}", label, xml);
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
                log.warn("[SUNAT] Mock: no se pudo firmar XML, se usara XML sin firma");
            }
        }
        return new XmlSigner.SignedXmlResult(xml, "MOCK");
    }

    private Path resolveEvidenceDir(ComprobanteVenta comp, SunatProperties.EvidenceProperties evidence) {
        if (!shouldSaveEvidence(evidence, evidence != null && evidence.isEnabled())) {
            return null;
        }
        String serie = comp.getSerie() != null ? comp.getSerie() : "NO_SERIE";
        int correlativo = comp.getCorrelativo() != null ? comp.getCorrelativo() : 0;
        String carpeta = serie + "-" + String.format("%08d", correlativo);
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
        Path target = dir.resolve(filename);
        try {
            Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[SUNAT] Evidencia guardada: {}", target);
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo guardar evidencia {}: {}", target, acortar(ex.getMessage()));
        }
    }

    private Path buildEvidenceDirPath(ComprobanteVenta comp, SunatProperties.EvidenceProperties evidence) {
        if (evidence == null) {
            return null;
        }
        String serie = comp.getSerie() != null ? comp.getSerie() : "NO_SERIE";
        int correlativo = comp.getCorrelativo() != null ? comp.getCorrelativo() : 0;
        String carpeta = serie + "-" + String.format("%08d", correlativo);
        return resolveEvidenceRoot(evidence).resolve(carpeta);
    }

    private Path resolveEvidenceRoot(SunatProperties.EvidenceProperties evidence) {
        String root = evidence != null ? evidence.getDir() : null;
        if (root == null || root.isBlank()) {
            root = "sunat-evidencias";
        }
        return Path.of(root);
    }

    private Path resolveEvidencePath(Path dir, String filename) {
        if (dir == null || filename == null) {
            return null;
        }
        Path path = dir.resolve(filename);
        return Files.exists(path) ? path : null;
    }

    private String readFileSafe(Path path) {
        if (path == null) {
            return null;
        }
        try {
            return Files.readString(path);
        } catch (IOException ex) {
            log.warn("[SUNAT] No se pudo leer evidencia {}: {}", path, acortar(ex.getMessage()));
            return null;
        }
    }

    private String prettyPrintXml(String xml) {
        if (xml == null || xml.isBlank()) {
            return xml;
        }
        try {
            var builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            var doc = builder.parse(new InputSource(new StringReader(xml)));
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(writer));
            return writer.toString();
        } catch (Exception ex) {
            return xml;
        }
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

    private String maskDocNumber(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String trimmed = value.trim();
        int len = trimmed.length();
        if (len <= 4) {
            return "****";
        }
        return "*".repeat(len - 4) + trimmed.substring(len - 4);
    }

    private String maskAddress(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 6) {
            return "***";
        }
        String start = trimmed.substring(0, 3);
        String end = trimmed.substring(trimmed.length() - 3);
        return start + "***" + end;
    }

    private String formatAmountForLog(BigDecimal val) {
        if (val == null) {
            return "0.00";
        }
        return val.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void validarCreditoSunatOrThrow(ComprobanteVenta comp) {
        if (comp.getFormaPago() == null || comp.getFormaPago() == FormaPagoComprobante.CONTADO) {
            return;
        }
        if (comp.getFormaPago() != FormaPagoComprobante.CREDITO) {
            return;
        }
        List<String> errores = new ArrayList<>();

        Integer numeroCuotas = comp.getCuotas();
        Integer diasEntreCuotas = comp.getFrecuenciaDias();
        LocalDate fechaPrimerVencimiento = comp.getFechaVencimiento();

        if (numeroCuotas == null || numeroCuotas < 1) {
            errores.add("Crédito: falta numero_cuotas");
        }
        if (fechaPrimerVencimiento == null) {
            errores.add("Crédito: falta fecha_primer_vencimiento");
        }
        if ((numeroCuotas != null && numeroCuotas > 1) && (diasEntreCuotas == null || diasEntreCuotas < 1)) {
            errores.add("Crédito: falta dias_entre_cuotas o cronograma de cuotas");
        }
        if (comp.getTotal() == null || comp.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            errores.add("Crédito: hay cuotas con fecha/monto inválidos");
        }

        LocalDate issueDate = resolveIssueDate(comp);
        if (fechaPrimerVencimiento != null && fechaPrimerVencimiento.isBefore(issueDate)) {
            errores.add("Crédito: hay cuotas con fecha/monto inválidos");
        }

        if (errores.isEmpty() && numeroCuotas != null && numeroCuotas >= 1) {
            BigDecimal total = comp.getTotal().setScale(2, RoundingMode.HALF_UP);
            BigDecimal base = total.divide(BigDecimal.valueOf(numeroCuotas), 2, RoundingMode.DOWN);
            BigDecimal sum = BigDecimal.ZERO;
            boolean invalid = false;
            for (int i = 1; i <= numeroCuotas; i++) {
                BigDecimal amount = (i == numeroCuotas) ? total.subtract(sum) : base;
                sum = sum.add(amount);
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    invalid = true;
                    break;
                }
                LocalDate due = i == 1 ? fechaPrimerVencimiento
                        : fechaPrimerVencimiento.plusDays((long) (diasEntreCuotas != null ? diasEntreCuotas : 0) * (i - 1));
                if (due == null || due.isBefore(issueDate)) {
                    invalid = true;
                    break;
                }
            }
            if (invalid) {
                errores.add("Crédito: hay cuotas con fecha/monto inválidos");
            } else if (sum.setScale(2, RoundingMode.HALF_UP).compareTo(total) != 0) {
                errores.add("Crédito: cuotas no cuadran con total");
            }
        }

        if (!errores.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, String.join("; ", errores));
        }
    }

    private LocalDate resolveIssueDate(ComprobanteVenta comp) {
        LocalDateTime issueDateTime = comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision();
        if (issueDateTime != null) {
            return issueDateTime.toLocalDate();
        }
        return LocalDate.now(ZONA_LIMA);
    }

    private LocalDateTime resolveIssueDateTime(ComprobanteVenta comp) {
        LocalDateTime issueDateTime = comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision();
        return Objects.requireNonNullElseGet(issueDateTime, () -> LocalDateTime.now(ZONA_LIMA));
    }

    private String resolveTipoDoc(ComprobanteVenta comp) {
        if (comp.getTipo() == null) {
            return null;
        }
        return comp.getTipo().name().equals("FACTURA") ? "01" : "03";
    }

    private String buildBaseName(ComprobanteVenta comp) {
        String tipoDoc = resolveTipoDoc(comp);
        if (tipoDoc == null || comp.getSerie() == null || comp.getCorrelativo() == null || sunatProperties.getRuc() == null) {
            return null;
        }
        String numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        return sunatProperties.getRuc() + "-" + tipoDoc + "-" + numero;
    }

    private boolean esAceptado(String responseCode) {
        if (responseCode == null) {
            return false;
        }
        return "0".equals(responseCode) || "0000".equals(responseCode);
    }

    private List<String> validarDatosSunat(ComprobanteVenta comp, String receptorError) {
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
            faltantes.add("receptor.tipo_doc_6");
        } else if ("6".equals(comp.getReceptorTipoDoc())) {
            if (comp.getReceptorNumDoc() == null || comp.getReceptorNumDoc().isBlank()
                    || comp.getReceptorNumDoc().length() != 11) {
                faltantes.add("receptor.ruc_11");
            }
        } else if ("1".equals(comp.getReceptorTipoDoc())) {
            if (comp.getReceptorNumDoc() == null || comp.getReceptorNumDoc().isBlank()
                    || comp.getReceptorNumDoc().length() != 8) {
                faltantes.add("receptor.dni_8");
            }
        } else {
            faltantes.add("receptor.tipo_doc");
        }
        if (comp.getReceptorNombre() == null || comp.getReceptorNombre().isBlank()) {
            faltantes.add("receptor.nombre");
        }
        if (receptorError != null && !receptorError.isBlank()) {
            faltantes.add(receptorError);
        }

        if (comp.getDetalles() == null || comp.getDetalles().isEmpty()) {
            faltantes.add("detalle.items");
        } else {
            int i = 1;
            for (var det : comp.getDetalles()) {
                if (det.getCantidad() == null || det.getCantidad() <= 0) {
                    faltantes.add("detalle[" + i + "].cantidad");
                }
                if (det.getPrecioUnitario() == null) {
                    faltantes.add("detalle[" + i + "].precio");
                }
                if (det.getTotal() == null) {
                    faltantes.add("detalle[" + i + "].total");
                }
                i++;
            }
        }
        if (comp.getSubtotal() == null || comp.getIgv() == null || comp.getTotal() == null) {
            faltantes.add("Faltan totales en comprobante (subtotal/igv/total)");
        } else {
            BigDecimal sumaTotal = comp.getSubtotal().add(comp.getIgv());
            if (!sonIguales(sumaTotal, comp.getTotal())) {
                faltantes.add("totales.cuadre");
            }
        }

        return faltantes;
    }

    private void registrarErrorSunat(ComprobanteVenta comp, String mensaje) {
        comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
        comp.setSunatEstado(SunatEstado.RECHAZADA);
        comp.setSunatMensaje(acortar(mensaje));
        comprobanteVentaRepository.save(comp);
    }

    private boolean esErrorFirmado(Throwable ex) {
        return contieneMensaje(ex, "No se pudo firmar el XML");
    }

    private boolean esErrorCertificado(Throwable ex) {
        return contieneCausa(ex, NoSuchFileException.class)
                || contieneCausa(ex, FileNotFoundException.class)
                || contieneMensaje(ex, "keystore")
                || contieneMensaje(ex, "PKCS12")
                || contieneMensaje(ex, "UnrecoverableKeyException");
    }

    private boolean esTimeout(Throwable ex) {
        return contieneCausa(ex, SocketTimeoutException.class) || contieneCausa(ex, ConnectException.class);
    }

    private boolean contieneCausa(Throwable ex, Class<?> tipo) {
        Throwable actual = ex;
        while (actual != null) {
            if (tipo.isInstance(actual)) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private boolean contieneMensaje(Throwable ex, String fragmento) {
        Throwable actual = ex;
        while (actual != null) {
            if (actual.getMessage() != null && actual.getMessage().contains(fragmento)) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private boolean sonIguales(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return false;
        }
        return a.setScale(2, RoundingMode.HALF_UP)
                .compareTo(b.setScale(2, RoundingMode.HALF_UP)) == 0;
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

    private ComprobanteSunatResponse mapearRespuesta(ComprobanteVenta comp) {
        ComprobanteSunatResponse resp = new ComprobanteSunatResponse();
        resp.setId(comp.getId());
        resp.setNumero(comp.getNumero());
        resp.setTipo(comp.getTipo());
        resp.setSunatEstado(comp.getSunatEstado());
        resp.setSunatMensaje(comp.getSunatMensaje());
        resp.setSunatHash(comp.getSunatHash());
        resp.setFechaEnvioSunat(comp.getFechaEnvioSunat());
        resp.setFechaRespuestaSunat(comp.getFechaRespuestaSunat());
        return resp;
    }

    private static final class SunatDebugPayload {
        public String tipoComprobante;
        public String serie;
        public Integer correlativo;
        public String rucEmisor;
        public String clienteDocTipo;
        public String clienteDocNro;
        public LocalDateTime fechaEmision;
        public String moneda;
        public BigDecimal totalGravada;
        public BigDecimal totalIgv;
        public BigDecimal totalTotal;
        public String formaPago;
        public String direccion;
        public List<SunatCuotaDebug> cuotas;
        public List<SunatItemDebug> detalleItems;
        public String hashFirma;
        public String nombreArchivo;
        public String ticket;
    }

    private static final class SunatCuotaDebug {
        public Integer nro;
        public LocalDate fechaVencimiento;
        public BigDecimal monto;
    }

    private static final class SunatItemDebug {
        public String sku;
        public String descripcion;
        public Integer cantidad;
        public BigDecimal precioUnit;
        public BigDecimal valorUnit;
        public BigDecimal subtotalItem;
        public BigDecimal igvUnit;
        public BigDecimal igvItem;
        public BigDecimal totalItem;
    }

    public enum EvidenceFile {
        SIGNED_XML,
        ZIP,
        CDR_ZIP
    }
}
