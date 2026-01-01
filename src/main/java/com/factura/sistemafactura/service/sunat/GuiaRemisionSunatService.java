package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.dto.sunat.GuiaRemisionSunatResponse;
import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.guias.GuiaRemision;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.repository.guias.GuiaRemisionRepository;
import com.factura.sistemafactura.service.ubigeo.UbigeoResolverService;
import com.factura.sistemafactura.sunat.builder.UblDespatchAdviceXmlBuilder;
import com.factura.sistemafactura.sunat.builder.UblDespatchAdviceXmlBuilder.GreReference;
import com.factura.sistemafactura.sunat.client.SunatSoapClient;
import com.factura.sistemafactura.sunat.client.SunatSoapFaultException;
import com.factura.sistemafactura.sunat.model.AddressInfo;
import com.factura.sistemafactura.sunat.util.CdrParser;
import com.factura.sistemafactura.sunat.util.SunatDocumentTypeResolver;
import com.factura.sistemafactura.sunat.util.XmlSigner;
import com.factura.sistemafactura.sunat.util.ZipUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.FileNotFoundException;
import java.io.StringReader;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class GuiaRemisionSunatService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Logger log = LoggerFactory.getLogger(GuiaRemisionSunatService.class);
    private static final String FLOW_GRE = "gre";
    private static final String GRE_TIPO_DOC_REMITENTE = "09";
    private static final String MENSAJE_PENDIENTE_TICKET = "ENVIADO_A_SUNAT_PENDIENTE_CDR";

    private final GuiaRemisionRepository guiaRemisionRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final NotaPedidoRepository notaPedidoRepository;
    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UbigeoResolverService ubigeoResolverService;
    private final UblDespatchAdviceXmlBuilder xmlBuilder;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;
    private final SunatEvidenceWriter evidenceWriter;
    private final SunatEvidenceKeyResolver evidenceKeyResolver;

    public GuiaRemisionSunatService(GuiaRemisionRepository guiaRemisionRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            NotaPedidoRepository notaPedidoRepository,
            SunatProperties sunatProperties,
            EmisorProperties emisorProperties,
            UbigeoResolverService ubigeoResolverService,
            SunatEvidenceWriter evidenceWriter,
            SunatEvidenceKeyResolver evidenceKeyResolver) {
        this.guiaRemisionRepository = guiaRemisionRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.notaPedidoRepository = notaPedidoRepository;
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.ubigeoResolverService = ubigeoResolverService;
        SunatProperties.GreProperties gre = sunatProperties != null ? sunatProperties.getGre() : null;
        boolean includeAdditionalReferences = gre != null && gre.isIncludeAdditionalReferences();
        String customizationId = "1.0";
        if (gre != null && gre.getCustomizationId() != null && !gre.getCustomizationId().isBlank()) {
            customizationId = gre.getCustomizationId().trim();
        }
        this.xmlBuilder = new UblDespatchAdviceXmlBuilder(emisorProperties, includeAdditionalReferences, customizationId);
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.cdrParser = new CdrParser();
        this.evidenceWriter = evidenceWriter;
        this.evidenceKeyResolver = evidenceKeyResolver;
    }

    @Transactional
    public GuiaRemisionSunatResponse enviarSunat(Long id, boolean reenviar) {
        GuiaRemision guia = guiaRemisionRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guia de remision no encontrada"));
        if (guia.getEstado() == GuiaRemisionEstado.ANULADA) {
            throw new IllegalStateException("No se puede enviar una guia ANULADA");
        }
        if (guia.getEstado() != GuiaRemisionEstado.EMITIDA) {
            throw new IllegalStateException("La guia debe estar EMITIDA para enviar a SUNAT");
        }
        if (guia.getSerie() == null || guia.getCorrelativo() == null) {
            throw new IllegalStateException("La guia no tiene numeracion");
        }
        if (guia.getDetalles() == null || guia.getDetalles().isEmpty()) {
            throw new IllegalStateException("La guia no tiene detalles para SUNAT");
        }
        if (guia.getSunatEstado() == null) {
            guia.setSunatEstado(SunatEstadoGuia.PENDIENTE);
        }
        if (!reenviar && guia.getSunatEstado() == SunatEstadoGuia.ACEPTADO) {
            throw new IllegalStateException("La guia ya fue ACEPTADA por SUNAT");
        }

        GreConfig config = resolveGreConfig(guia);
        validarGreConfig(config);
        AddressInfo partida = ubigeoResolverService.resolvePartidaFromGuia(guia);
        AddressInfo llegada = ubigeoResolverService.resolveLlegadaFromGuia(guia);
        List<String> faltantes = validarDatosSunat(config.url);
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Datos incompletos para SUNAT: " + String.join(", ", faltantes));
        }

        String traceId = UUID.randomUUID().toString();
        String baseName = buildBaseName(config.tipoDoc, guia);
        String docId = evidenceKeyResolver.buildDocId(config.tipoDoc, guia.getSerie(), guia.getCorrelativo());
        if (baseName == null || docId == null) {
            throw new IllegalStateException("No se pudo construir nombre de archivo GRE");
        }
        GreReference referencia = buildReferencia(guia);

        log.info("[SUNAT_GRE_ENVIAR] traceId={} guiaId={} numero={} endpoint={} tipo={}",
                traceId, guia.getId(), guia.getNumero(), config.url, config.tipoDoc);
        log.info("[SUNAT_GRE_ARCHIVOS] xml={} zip={}", baseName + ".xml", baseName + ".zip");

        String certPathResolved = null;
        if (!sunatProperties.isMock()) {
            certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        }

        guia.setSunatEstado(SunatEstadoGuia.ENVIADO);
        guia.setSunatFechaEnvio(LocalDateTime.now(ZONA_LIMA));
        guia.setSunatMensaje(null);
        guia.setSunatTicket(null);
        guia.setSunatHash(null);
        guia.setSunatCdrNombre(null);
        guia.setSunatCdrPath(null);
        guia.setSunatXmlPath(null);
        guia.setSunatZipPath(null);
        guiaRemisionRepository.save(guia);

        String responseCode = null;
        String responseMessage = null;
        try {
            String xml = xmlBuilder.buildDespatchAdviceXml(guia, partida, llegada, referencia, config.tipoDoc);
            XmlSigner.SignedXmlResult signed = buildSignedXml(xml, certPathResolved);
            byte[] zipBytes = zipUtil.zip(baseName + ".xml", signed.getXmlFirmado().getBytes(StandardCharsets.UTF_8));

            if (sunatProperties.isMock()) {
                guia.setSunatEstado(SunatEstadoGuia.ACEPTADO);
                guia.setSunatHash(signed.getSignatureValue());
                guia.setSunatTicket(null);
                guia.setSunatMensaje("Simulado");
                guia.setSunatFechaRespuesta(LocalDateTime.now(ZONA_LIMA));
                saveEvidence(traceId, docId, signed.getXmlFirmado(), zipBytes, null, guia);
                GuiaRemision guardada = guiaRemisionRepository.save(guia);
                return mapearRespuesta(guardada, null, "Simulado");
            }

            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            SunatSoapClient.SoapResult soapResult = soapClient.sendGreRemitenteWithTrace(
                    traceId,
                    config.url,
                    username,
                    sunatProperties.getClave(),
                    baseName + ".zip",
                    zipBytes);

            String ticket = extraerTicketDesdeSoap(soapResult.getResponseXml());
            byte[] cdrZip = soapResult.getCdrZip();
            boolean hasCdr = cdrZip != null && cdrZip.length > 0;
            boolean hasTicket = ticket != null && !ticket.isBlank();
            String descripcion = null;

            if (hasCdr) {
                CdrParser.ZipExtraction extraction = cdrParser.extractXmlFromZip(cdrZip);
                byte[] cdrXml = extraction.getXmlBytes();
                if (cdrXml != null && cdrXml.length > 0) {
                    CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                    responseCode = cdr.getResponseCode();
                    descripcion = cdr.getDescription();
                } else {
                    descripcion = "CDR XML vacio";
                }
            } else {
                descripcion = "SIN_CDR (sin applicationResponse)";
            }

            guia.setSunatHash(signed.getSignatureValue());
            guia.setSunatTicket(hasTicket ? ticket : null);
            guia.setSunatFechaRespuesta(LocalDateTime.now(ZONA_LIMA));
            guia.setSunatCdrNombre(hasCdr ? "R-" + baseName + ".zip" : null);

            if (!hasCdr && hasTicket) {
                responseMessage = MENSAJE_PENDIENTE_TICKET;
                guia.setSunatMensaje(MENSAJE_PENDIENTE_TICKET);
                guia.setSunatEstado(SunatEstadoGuia.PENDIENTE_TICKET);
            } else {
                responseMessage = descripcion;
                guia.setSunatMensaje(acortar(descripcion));
                guia.setSunatEstado(resolveEstado(responseCode, cdrZip));
            }

            log.info("[SUNAT_GRE_RESP] guiaId={} status={} code={} message={}",
                    guia.getId(), guia.getSunatEstado(), responseCode, acortar(responseMessage));

            saveEvidence(traceId, docId, signed.getXmlFirmado(), zipBytes, cdrZip, guia);
        } catch (SunatSoapFaultException ex) {
            String faultCode = ex.getFaultCode();
            String faultString = ex.getFaultString();
            String detail = ex.getDetail();
            log.error("[SUNAT_GRE][SOAPFAULT] traceId={} guiaId={} faultCode={} faultString={} detail={}",
                    traceId, guia.getId(), faultCode, faultString, detail, ex);
            String responseXml = ex.getResponseXml();
            if (responseXml != null && !responseXml.isBlank()) {
                log.error("[SUNAT_GRE][SOAPFAULT_RESPONSE] traceId={} guiaId={} xml={}",
                        traceId, guia.getId(), responseXml);
            }
            String fault = acortar(ex.getMessage());
            registrarErrorSunat(guia, "SOAPFault SUNAT: " + fault);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SOAPFault SUNAT: " + fault);
        } catch (IllegalStateException ex) {
            if (esErrorCertificado(ex)) {
                registrarErrorSunat(guia, "No se pudo cargar certificado");
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo cargar certificado");
            }
            if (esErrorFirmado(ex)) {
                registrarErrorSunat(guia, "Error al firmar XML");
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al firmar XML");
            }
            registrarErrorSunat(guia, "Error procesando SUNAT");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error procesando SUNAT");
        } catch (Exception ex) {
            if (esTimeout(ex)) {
                registrarErrorSunat(guia, "Timeout conectando a SUNAT");
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Timeout conectando a SUNAT");
            }
            registrarErrorSunat(guia, "Error enviando a SUNAT");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error enviando a SUNAT");
        }

        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, responseCode, responseMessage);
    }

    @Transactional
    public GuiaRemisionSunatResponse consultarTicket(Long guiaId) {
        GuiaRemision guia = guiaRemisionRepository.findById(guiaId)
                .orElseThrow(() -> new IllegalArgumentException("Guia de remision no encontrada"));
        if (guia.getSunatTicket() == null || guia.getSunatTicket().isBlank()) {
            throw new IllegalStateException("No existe ticket SUNAT para la guia");
        }
        if (guia.getSunatEstado() == SunatEstadoGuia.ACEPTADO
                || guia.getSunatEstado() == SunatEstadoGuia.OBSERVADO
                || guia.getSunatEstado() == SunatEstadoGuia.RECHAZADO) {
            return mapearRespuesta(guia, null, guia.getSunatMensaje());
        }

        GreConfig config = resolveGreConfig(guia);
        validarGreConfig(config);
        String baseName = buildBaseName(config.tipoDoc, guia);
        String docId = evidenceKeyResolver.buildDocId(config.tipoDoc, guia.getSerie(), guia.getCorrelativo());
        if (baseName == null || docId == null) {
            throw new IllegalStateException("No se pudo construir nombre de archivo GRE");
        }

        String traceId = UUID.randomUUID().toString();
        log.info("[SUNAT_GRE_TICKET] traceId={} guiaId={} ticket={}", traceId, guia.getId(), guia.getSunatTicket());

        SunatSoapClient.SoapStatusResult statusResult;
        try {
            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            statusResult = soapClient.getStatusWithTrace(
                    traceId,
                    config.url,
                    username,
                    sunatProperties.getClave(),
                    guia.getSunatTicket());
        } catch (SunatSoapFaultException ex) {
            String fault = acortar(ex.getMessage());
            log.warn("[SUNAT_GRE_TICKET] SOAPFault: {}", fault);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SOAPFault SUNAT: " + fault);
        } catch (Exception ex) {
            if (esTimeout(ex)) {
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Timeout consultando SUNAT");
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error consultando SUNAT");
        }

        byte[] cdrZip = statusResult != null ? statusResult.getContent() : null;
        boolean hasCdr = cdrZip != null && cdrZip.length > 0;
        String responseCode = null;
        String responseMessage = null;
        LocalDateTime now = LocalDateTime.now(ZONA_LIMA);

        if (hasCdr) {
            CdrParser.ZipExtraction extraction = cdrParser.extractXmlFromZip(cdrZip);
            byte[] cdrXml = extraction.getXmlBytes();
            if (cdrXml != null && cdrXml.length > 0) {
                CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                responseCode = cdr.getResponseCode();
                responseMessage = cdr.getDescription();
            } else {
                responseMessage = "CDR XML vacio";
            }

            guia.setSunatCdrNombre("R-" + baseName + ".zip");
            guia.setSunatEstado(resolveEstado(responseCode, cdrZip));
            guia.setSunatMensaje(acortar(responseMessage));
            guia.setSunatFechaRespuesta(now);
            saveCdrEvidence(traceId, docId, cdrZip, guia);
        } else {
            String statusMessage = statusResult != null ? statusResult.getStatusMessage() : null;
            String mensaje = (statusMessage != null && !statusMessage.isBlank())
                    ? acortar(statusMessage)
                    : MENSAJE_PENDIENTE_TICKET;
            guia.setSunatEstado(SunatEstadoGuia.PENDIENTE_TICKET);
            guia.setSunatMensaje(mensaje);
            guia.setSunatFechaRespuesta(now);
            responseMessage = mensaje;
        }

        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, responseCode, responseMessage);
    }

    @Transactional(readOnly = true)
    public SunatEvidencePayload fetchEvidence(Long id, EvidenceFile type, String traceId) {
        GuiaRemision guia = guiaRemisionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guia de remision no encontrada"));
        GreConfig config = resolveGreConfig(guia);
        String docId = evidenceKeyResolver.buildDocId(config.tipoDoc, guia.getSerie(), guia.getCorrelativo());
        String key = resolveEvidenceKey(type, docId);
        return evidenceWriter.fetchByKey(traceId, FLOW_GRE, key);
    }

    private String resolveEvidenceKey(EvidenceFile type, String docId) {
        if (type == null || docId == null) {
            return null;
        }
        switch (type) {
            case SIGNED_XML:
                return evidenceKeyResolver.buildSentXmlKey(FLOW_GRE, docId);
            case ZIP:
                return evidenceKeyResolver.buildSentZipKey(FLOW_GRE, docId);
            case CDR_ZIP:
                return evidenceKeyResolver.buildCdrZipKey(FLOW_GRE, docId);
            default:
                return null;
        }
    }

    private void saveEvidence(String traceId,
            String docId,
            String signedXml,
            byte[] zipBytes,
            byte[] cdrZip,
            GuiaRemision guia) {
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        if (docId == null || evidence == null || !evidence.isEnabled()) {
            return;
        }
        String xmlKey = evidenceKeyResolver.buildSentXmlKey(FLOW_GRE, docId);
        String zipKey = evidenceKeyResolver.buildSentZipKey(FLOW_GRE, docId);
        String cdrKey = evidenceKeyResolver.buildCdrZipKey(FLOW_GRE, docId);
        evidenceWriter.saveIfOutcomeWithResult(traceId, FLOW_GRE, docId, true, signedXml, zipBytes, cdrZip, evidence);
        if (xmlKey != null) {
            guia.setSunatXmlPath(xmlKey);
        }
        if (zipKey != null) {
            guia.setSunatZipPath(zipKey);
        }
        if (cdrZip != null && cdrKey != null) {
            guia.setSunatCdrPath(cdrKey);
        }
    }

    private void saveCdrEvidence(String traceId, String docId, byte[] cdrZip, GuiaRemision guia) {
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        if (docId == null || evidence == null || !evidence.isEnabled() || cdrZip == null || cdrZip.length == 0) {
            return;
        }
        String cdrKey = evidenceKeyResolver.buildCdrZipKey(FLOW_GRE, docId);
        evidenceWriter.saveIfOutcomeWithResult(traceId, FLOW_GRE, docId, true, null, null, cdrZip, evidence);
        if (cdrKey != null) {
            guia.setSunatCdrPath(cdrKey);
        }
    }

    private GuiaRemisionSunatResponse mapearRespuesta(GuiaRemision guia, String cdrCode, String cdrDesc) {
        GuiaRemisionSunatResponse resp = new GuiaRemisionSunatResponse();
        resp.setId(guia.getId());
        resp.setSerie(guia.getSerie());
        resp.setCorrelativo(guia.getCorrelativo());
        String numero = guia.getNumero();
        if (numero == null || numero.isBlank()) {
            numero = guia.getSerie() + "-" + String.format("%08d", guia.getCorrelativo());
        }
        resp.setNumero(numero);
        resp.setSunatEstado(guia.getSunatEstado());
        resp.setSunatMensaje(guia.getSunatMensaje());
        resp.setSunatTicket(guia.getSunatTicket());
        resp.setSunatHash(guia.getSunatHash());
        resp.setSunatCdrNombre(guia.getSunatCdrNombre());
        resp.setCdrCodigo(cdrCode);
        resp.setCdrDescripcion(cdrDesc);
        resp.setFechaEnvioSunat(guia.getSunatFechaEnvio());
        resp.setFechaRespuestaSunat(guia.getSunatFechaRespuesta());
        return resp;
    }

    private GreReference buildReferencia(GuiaRemision guia) {
        if (guia.getOrigenTipo() == null || guia.getOrigenId() == null) {
            return null;
        }
        if (guia.getOrigenTipo() == GuiaRemisionOrigenTipo.COMPROBANTE) {
            ComprobanteVenta comp = comprobanteVentaRepository.findById(guia.getOrigenId()).orElse(null);
            if (comp == null) {
                return null;
            }
            String tipo = SunatDocumentTypeResolver.resolveDocumentTypeCode(comp);
            String numero = comp.getNumero();
            if (numero == null || numero.isBlank()) {
                if (comp.getSerie() != null && comp.getCorrelativo() != null) {
                    numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
                }
            }
            String descripcion = comp.getTipo() != null ? comp.getTipo().name() : "COMPROBANTE";
            return new GreReference(tipo, numero, descripcion);
        }
        if (guia.getOrigenTipo() == GuiaRemisionOrigenTipo.NOTA_PEDIDO) {
            NotaPedido nota = notaPedidoRepository.findById(guia.getOrigenId()).orElse(null);
            if (nota == null) {
                return null;
            }
            String numero = nota.getNumero();
            if (numero == null || numero.isBlank()) {
                if (nota.getSerie() != null && nota.getCorrelativo() != null) {
                    numero = nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
                }
            }
            return new GreReference("00", numero, "NOTA_PEDIDO");
        }
        return null;
    }

    private GreConfig resolveGreConfig(GuiaRemision guia) {
        String remitenteUrl = resolveGreRemitenteUrl();
        return new GreConfig(remitenteUrl, GRE_TIPO_DOC_REMITENTE);
    }

    private void validarGreConfig(GreConfig config) {
        if (config == null) {
            throw new IllegalStateException("Configuracion GRE no disponible");
        }
        if (!GRE_TIPO_DOC_REMITENTE.equals(config.tipoDoc)) {
            throw new IllegalStateException("Tipo de CPE GRE invalido. Debe ser 09 (Remitente)");
        }
        String remitenteUrl = resolveGreRemitenteUrl();
        if (remitenteUrl == null || remitenteUrl.isBlank()) {
            throw new IllegalStateException(
                    "Endpoint GRE remitente no configurado (sunat.gre.remitente-url o sunat.gre.base-url)");
        }
        if (config.url == null || !config.url.trim().equals(remitenteUrl.trim())) {
            throw new IllegalStateException("Endpoint GRE invalido. Debe usarse greRemitenteService");
        }
    }

    private String normalizeTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return "09";
        }
        return tipo.trim();
    }

    private String buildBaseName(String tipoDoc, GuiaRemision guia) {
        if (tipoDoc == null || guia.getSerie() == null || guia.getCorrelativo() == null
                || sunatProperties.getRuc() == null) {
            return null;
        }
        String numero = guia.getSerie() + "-" + String.format("%08d", guia.getCorrelativo());
        return sunatProperties.getRuc() + "-" + tipoDoc + "-" + numero;
    }

    private List<String> validarDatosSunat(String endpoint) {
        List<String> faltantes = new ArrayList<>();
        if (endpoint == null || endpoint.isBlank()) {
            faltantes.add("sunat.gre.remitente-url/sunat.gre.base-url");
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
        return faltantes;
    }

    private String resolveGreRemitenteUrl() {
        SunatProperties.GreProperties gre = sunatProperties.getGre();
        if (gre == null) {
            return null;
        }
        String remitenteUrl = gre.getRemitenteUrl();
        if (remitenteUrl == null || remitenteUrl.isBlank()) {
            remitenteUrl = gre.getBaseUrl();
        }
        return remitenteUrl;
    }

    private XmlSigner.SignedXmlResult buildSignedXml(String xml, String certPathResolved) {
        if (!sunatProperties.isMock()) {
            String certPath = certPathResolved != null ? certPathResolved
                    : resolveCertPathOrThrow(sunatProperties.getCertPath());
            return xmlSigner.signXml(xml, certPath, sunatProperties.getCertPassword());
        }
        if (certPathResolved != null) {
            try {
                return xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
            } catch (IllegalStateException ex) {
                log.warn("[SUNAT_GRE] Mock: no se pudo firmar XML, se usara XML sin firma");
            }
        }
        return new XmlSigner.SignedXmlResult(xml, "MOCK");
    }

    private String resolveCertPathOrThrow(String certPath) {
        if (certPath == null || certPath.isBlank()) {
            throw new IllegalStateException("Certificado PFX no configurado");
        }
        return certPath.trim();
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
            log.debug("[SUNAT_GRE] No se pudo parsear ticket: {}", acortar(ex.getMessage()));
        }
        return null;
    }

    private SunatEstadoGuia resolveEstado(String responseCode, byte[] cdrZip) {
        if (cdrZip == null || cdrZip.length == 0) {
            return SunatEstadoGuia.ERROR;
        }
        if (esAceptado(responseCode)) {
            return SunatEstadoGuia.ACEPTADO;
        }
        if (esObservado(responseCode)) {
            return SunatEstadoGuia.OBSERVADO;
        }
        return SunatEstadoGuia.RECHAZADO;
    }

    private boolean esAceptado(String responseCode) {
        if (responseCode == null) {
            return false;
        }
        return "0".equals(responseCode) || "0000".equals(responseCode);
    }

    private boolean esObservado(String responseCode) {
        if (responseCode == null || responseCode.isBlank()) {
            return false;
        }
        try {
            int code = Integer.parseInt(responseCode.trim());
            return code > 0 && code < 2000;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private void registrarErrorSunat(GuiaRemision guia, String mensaje) {
        guia.setSunatFechaRespuesta(LocalDateTime.now(ZONA_LIMA));
        guia.setSunatEstado(SunatEstadoGuia.ERROR);
        guia.setSunatMensaje(acortar(mensaje));
        guiaRemisionRepository.save(guia);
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

    private boolean contieneMensaje(Throwable ex, String needle) {
        if (ex == null || needle == null) {
            return false;
        }
        String msg = ex.getMessage();
        if (msg != null && msg.contains(needle)) {
            return true;
        }
        return contieneMensaje(ex.getCause(), needle);
    }

    private boolean contieneCausa(Throwable ex, Class<?> clazz) {
        if (ex == null || clazz == null) {
            return false;
        }
        if (clazz.isAssignableFrom(ex.getClass())) {
            return true;
        }
        return contieneCausa(ex.getCause(), clazz);
    }

    private String acortar(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 255) {
            return trimmed;
        }
        return trimmed.substring(0, 252) + "...";
    }

    private static class GreConfig {
        private final String url;
        private final String tipoDoc;

        private GreConfig(String url, String tipoDoc) {
            this.url = url;
            this.tipoDoc = tipoDoc;
        }
    }

    public enum EvidenceFile {
        SIGNED_XML,
        ZIP,
        CDR_ZIP
    }
}
