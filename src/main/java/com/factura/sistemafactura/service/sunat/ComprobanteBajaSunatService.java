package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.dto.sunat.ComprobanteBajaSunatResponse;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.exception.business.ConflictException;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.MovimientoStockService;
import com.factura.sistemafactura.sunat.builder.UblVoidedDocumentsXmlBuilder;
import com.factura.sistemafactura.sunat.client.SunatSoapClient;
import com.factura.sistemafactura.sunat.util.XmlSigner;
import com.factura.sistemafactura.sunat.util.ZipUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.factura.sistemafactura.sunat.client.SunatSoapFaultException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class ComprobanteBajaSunatService {

    private static final Logger log = LoggerFactory.getLogger(ComprobanteBajaSunatService.class);
    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter BAJA_ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final NotaCreditoRepository notaCreditoRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final MovimientoStockService movimientoStockService;
    private final UsuarioRepository usuarioRepository;
    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UblVoidedDocumentsXmlBuilder voidedBuilder;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final SunatEvidenceWriter evidenceWriter;
    private final SunatEvidenceKeyResolver evidenceKeyResolver;

    public ComprobanteBajaSunatService(ComprobanteVentaRepository comprobanteVentaRepository,
            NotaCreditoRepository notaCreditoRepository,
            MovimientoStockRepository movimientoStockRepository,
            MovimientoStockService movimientoStockService,
            UsuarioRepository usuarioRepository,
            SunatProperties sunatProperties,
            EmisorProperties emisorProperties,
            SunatEvidenceWriter evidenceWriter,
            SunatEvidenceKeyResolver evidenceKeyResolver) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.notaCreditoRepository = notaCreditoRepository;
        this.movimientoStockRepository = movimientoStockRepository;
        this.movimientoStockService = movimientoStockService;
        this.usuarioRepository = usuarioRepository;
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.voidedBuilder = new UblVoidedDocumentsXmlBuilder(emisorProperties);
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.evidenceWriter = evidenceWriter;
        this.evidenceKeyResolver = evidenceKeyResolver;
    }

    @Transactional(noRollbackFor = SunatBajaException.class)
    public ComprobanteBajaSunatResponse enviarBaja(Long id, String motivo, String codigo) {
        String traceId = UUID.randomUUID().toString();
        String paso = "validacion";
        String motivoBaja = normalizarMotivo(motivo);
        ComprobanteVenta comp = null;
        try {
            validarMotivo(motivoBaja);
            paso = "lock";
            comp = comprobanteVentaRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
            validarComprobanteParaBaja(comp);
            if (comp.getSunatBajaTicket() != null && !comp.getSunatBajaTicket().isBlank()) {
                if (comp.getSunatBajaEstado() == SunatEstado.PENDIENTE || comp.getSunatBajaEstado() == SunatEstado.ACEPTADA) {
                    log.info("[BAJA_SUNAT_SKIP] traceId={} compId={} motivo=ya_enviada estado={}",
                            traceId, comp.getId(), comp.getSunatBajaEstado());
                    return mapearRespuesta(comp);
                }
            }
            String codigoMotivo = normalizarCodigo(codigo);
            String razon = buildMotivoConCodigo(motivoBaja, codigoMotivo);
            comp.setMotivoBaja(motivoBaja);
            comp.setSunatBajaMotivoCodigo(codigoMotivo);

            LocalDate issueDate = resolveIssueDate(comp);
            asegurarBajaSerieCorrelativo(comp, issueDate);
            String voidedId = buildBajaId(comp);
            LocalDate referenceDate = resolveReferenceDate(comp, issueDate);
            paso = "xml";
            validarEmisor();
            UblVoidedDocumentsXmlBuilder.VoidedLineInfo lineInfo = voidedBuilder.resolveVoidedLineInfo(comp);
            log.info("[RA_VOIDED_LINE] compId={} compNumero={} compSerie={} compTipo={} resolvedTypeCode={} resolvedSerialID={} resolvedNumberID={}",
                    comp.getId(),
                    comp.getNumero(),
                    comp.getSerie(),
                    comp.getTipo(),
                    lineInfo.getDocumentTypeCode(),
                    lineInfo.getDocumentSerialId(),
                    lineInfo.getDocumentNumberId());
            String xml = voidedBuilder.buildVoidedDocumentsXml(comp, voidedId, referenceDate, issueDate, razon, lineInfo);
            String baseName = buildBaseName(voidedId);
            String endpoint = sunatProperties.getUrl();
            log.info("[BAJA_SUNAT_EMISOR] traceId={} ruc={} razon={}",
                    traceId,
                    emisorProperties.getRuc(),
                    limpiarTexto(emisorProperties.getRazonSocial()));
            validarXmlBasico(xml, voidedId, referenceDate, issueDate, comp, lineInfo);
            persistirXmlDebug(xml, baseName, traceId);

            log.info("[BAJA_SUNAT_ENVIAR] traceId={} compId={} numero={} serie={} correlativo={} tipo={} motivo={} endpoint={} mock={}",
                    traceId,
                    comp.getId(),
                    comp.getNumero(),
                    comp.getSerie(),
                    comp.getCorrelativo(),
                    comp.getTipo(),
                    motivoBaja,
                    endpoint,
                    sunatProperties.isMock());
            if (sunatProperties.isMock()) {
                String ticket = "MOCK-" + voidedId;
                comp.setSunatBajaTicket(ticket);
                comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
                comp.setSunatBajaMensaje("Simulado");
                comp.setFechaEnvioBaja(LocalDateTime.now(ZONA_LIMA));
                comp.setMotivoBaja(motivoBaja);
                comprobanteVentaRepository.save(comp);
                log.info("[BAJA_SUNAT_TICKET] traceId={} compId={} ticket={}", traceId, comp.getId(), ticket);
                return mapearRespuesta(comp);
            }

            paso = "firma";
            String certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
            XmlSigner.SignedXmlResult signed = xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
            paso = "zip";
            log.info("[BAJA_SUNAT_ZIP] traceId={} zipName={} entryName={}", traceId, baseName + ".zip", baseName + ".xml");
            byte[] zipBytes = zipUtil.zip(baseName + ".xml",
                    signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));

            paso = "sendSummary";
            String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
            SunatSoapClient.SoapTicketResult soapResult = soapClient.sendSummaryWithTrace(
                    traceId,
                    sunatProperties.getUrl(),
                    username,
                    sunatProperties.getClave(),
                    baseName + ".zip",
                    zipBytes);

            paso = "ticket";
            String ticket = soapResult.getTicket();
            if (ticket == null || ticket.isBlank()) {
                throw new IllegalStateException("SUNAT no devolvió ticket de baja");
            }

            comp.setSunatBajaTicket(ticket);
            comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
            comp.setSunatBajaMensaje("Enviado");
            comp.setFechaEnvioBaja(LocalDateTime.now(ZONA_LIMA));
            comprobanteVentaRepository.save(comp);
            log.info("[BAJA_SUNAT_TICKET] traceId={} compId={} ticket={}", traceId, comp.getId(), ticket);
            return mapearRespuesta(comp);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            log.warn("[BAJA_SUNAT_VALIDATION] traceId={} paso={} msg={}", traceId, paso, ex.getMessage());
            throw ex;
        } catch (ConflictException ex) {
            log.warn("[BAJA_SUNAT_VALIDATION] traceId={} paso={} msg={}", traceId, paso, ex.getMessage());
            throw ex;
        } catch (SunatSoapFaultException ex) {
            String detalle = construirDetalleError(ex);
            log.error("[BAJA_SUNAT_ERROR] traceId={} paso={} detalle={}", traceId, paso, detalle, ex);
            registrarErrorBaja(comp, detalle);
            throw new SunatBajaException(traceId, paso, detalle, ex);
        } catch (Exception ex) {
            String detalle = construirDetalleError(ex);
            log.error("[BAJA_SUNAT_ERROR] traceId={} paso={} detalle={}", traceId, paso, detalle, ex);
            registrarErrorBaja(comp, detalle);
            throw new SunatBajaException(traceId, paso, detalle, ex);
        }
    }

    @Transactional(noRollbackFor = SunatEvidenceBajaException.class)
    public ComprobanteBajaSunatResponse consultarBaja(Long id) {
        String traceId = UUID.randomUUID().toString();
        ComprobanteVenta comp = comprobanteVentaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        log.info("[BAJA_SUNAT_CONSULTAR] traceId={} compId={} ticket={}", traceId, comp.getId(), comp.getSunatBajaTicket());
        if (comp.getSunatBajaTicket() == null || comp.getSunatBajaTicket().isBlank()) {
            throw new IllegalStateException("No existe ticket de baja");
        }
        SunatProperties.EvidenceProperties evidence = sunatProperties.getEvidence();
        if (comp.getSunatBajaEstado() == SunatEstado.ACEPTADA
                && comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA
                && !needsBajaEvidenceUpload(comp, evidence)) {
            log.debug("[BAJA_SUNAT_RESULT] compId={} estado=ACEPTADA reason=ya_aprobada", comp.getId());
            return mapearRespuesta(comp);
        }

        SunatSoapClient.SoapStatusResult statusResult = consultarEstadoSunat(traceId, comp.getSunatBajaTicket());

        String statusCode = statusResult.getStatusCode();
        String statusMessage = statusResult.getStatusMessage();
        if (statusCode == null || statusCode.isBlank()) {
            throw new IllegalStateException("SUNAT no devolvió estado de baja");
        }
        LocalDateTime now = LocalDateTime.now(ZONA_LIMA);
        if (isPendiente(statusCode)) {
            comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
            comp.setSunatBajaMensaje(acortar(statusMessage));
            comp.setFechaRespuestaBaja(now);
            comprobanteVentaRepository.save(comp);
            log.info("[BAJA_SUNAT_RESULT] traceId={} compId={} estado=PENDIENTE msg={}",
                    traceId, comp.getId(), acortar(statusMessage));
            return mapearRespuesta(comp);
        }

        if (isAceptada(statusCode)) {
            comp.setSunatBajaEstado(SunatEstado.ACEPTADA);
            comp.setSunatBajaMensaje(acortar(statusMessage));
            comp.setFechaRespuestaBaja(now);
            String evidenceWarning = guardarEvidenciaBajaAceptada(comp, statusResult.getContent(), traceId);

            if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
                comprobanteVentaRepository.save(comp);
                log.info("[BAJA_SUNAT_RESULT] compId={} estado=ACEPTADA skip=ya_anulado_nc", comp.getId());
                ComprobanteBajaSunatResponse resp = mapearRespuesta(comp);
                if (evidenceWarning != null) {
                    throw new SunatEvidenceBajaException(resp, evidenceWarning);
                }
                return resp;
            }

            if (comp.getEstado() != EstadoComprobanteVenta.ANULADO_POR_BAJA) {
                Usuario usuario = obtenerUsuarioActual();
                comp.setEstado(EstadoComprobanteVenta.ANULADO_POR_BAJA);
                comp.setFechaAnulacion(now);
                if (usuario != null && usuario.getId() != null) {
                    comp.setAnuladoPor(crearReferenciaUsuario(usuario.getId()));
                }
                registrarMovimientosBaja(comp, usuario, comp.getMotivoBaja());
            }
            comprobanteVentaRepository.save(comp);
            log.info("[BAJA_SUNAT_RESULT] traceId={} compId={} estado=ACEPTADA", traceId, comp.getId());
            ComprobanteBajaSunatResponse resp = mapearRespuesta(comp);
            if (evidenceWarning != null) {
                throw new SunatEvidenceBajaException(resp, evidenceWarning);
            }
            return resp;
        }

        comp.setSunatBajaEstado(SunatEstado.RECHAZADA);
        comp.setSunatBajaMensaje(acortar(statusMessage));
        comp.setFechaRespuestaBaja(now);
        comprobanteVentaRepository.save(comp);
        log.info("[BAJA_SUNAT_RESULT] traceId={} compId={} estado=RECHAZADA msg={}",
                traceId, comp.getId(), acortar(statusMessage));
        return mapearRespuesta(comp);
    }

    private void validarComprobanteParaBaja(ComprobanteVenta comp) {
        if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA) {
            throw new IllegalStateException("El comprobante ya fue anulado por baja.");
        }
        if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
            throw new IllegalStateException("No se puede dar de baja: el comprobante fue anulado por NC.");
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalStateException("Solo se puede dar de baja comprobantes emitidos.");
        }
        if (comp.getSerie() == null || comp.getCorrelativo() == null) {
            throw new IllegalStateException("El comprobante no tiene numeración.");
        }
        if (comp.getSunatEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("Solo se puede dar de baja si SUNAT aceptó el comprobante.");
        }
        boolean nc01Aceptada = notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                comp.getId(), "01", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA);
        if (nc01Aceptada) {
            throw new IllegalStateException("No se puede dar de baja: el comprobante ya fue anulado por NC 01 aceptada.");
        }
        boolean nc02Aceptada = notaCreditoRepository.existsByComprobanteVentaIdAndMotivoCodigoAndEstadoAndSunatEstado(
                comp.getId(), "02", EstadoComprobanteNota.EMITIDA, SunatEstado.ACEPTADA);
        if (nc02Aceptada) {
            throw new IllegalStateException("No se puede dar de baja: el comprobante ya fue anulado por NC 02 aceptada.");
        }
    }

    private void validarMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Motivo de baja es obligatorio.");
        }
        if (motivo.length() < 5) {
            throw new IllegalArgumentException("Motivo de baja es muy corto.");
        }
    }

    private String normalizarMotivo(String motivo) {
        if (motivo == null) {
            return "";
        }
        String trimmed = motivo.trim();
        if (trimmed.length() > 255) {
            return trimmed.substring(0, 255);
        }
        return trimmed;
    }

    private String normalizarCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        String trimmed = codigo.trim();
        if (trimmed.isBlank()) {
            return null;
        }
        if (trimmed.length() > 4) {
            return trimmed.substring(0, 4);
        }
        return trimmed;
    }

    private String buildMotivoConCodigo(String motivo, String codigo) {
        String motivoSafe = motivo != null ? motivo.trim() : "";
        if (codigo == null || codigo.isBlank()) {
            return motivoSafe;
        }
        return codigo.trim() + " - " + motivoSafe;
    }

    private String buildBajaId(ComprobanteVenta comp) {
        if (comp != null) {
            String serie = comp.getSunatBajaRaSerie();
            String correlativo = comp.getSunatBajaRaCorrelativo();
            if (serie != null && !serie.isBlank() && correlativo != null && !correlativo.isBlank()) {
                return serie + "-" + correlativo;
            }
        }
        LocalDate fecha = comp != null && comp.getFechaEnvioBaja() != null
                ? comp.getFechaEnvioBaja().toLocalDate()
                : LocalDate.now(ZONA_LIMA);
        return buildBajaId(comp, fecha);
    }

    private String buildBajaId(ComprobanteVenta comp, LocalDate fecha) {
        String fechaId = (fecha != null ? fecha : LocalDate.now(ZONA_LIMA)).format(BAJA_ID_FORMAT);
        String correlativo = comp != null ? formatBajaCorrelativo(comp.getId()) : "001";
        return "RA-" + fechaId + "-" + correlativo;
    }

    private void asegurarBajaSerieCorrelativo(ComprobanteVenta comp, LocalDate issueDate) {
        if (comp == null) {
            return;
        }
        boolean cambiado = false;
        if (comp.getSunatBajaRaSerie() == null || comp.getSunatBajaRaSerie().isBlank()) {
            comp.setSunatBajaRaSerie(buildBajaSerie(issueDate));
            cambiado = true;
        }
        if (comp.getSunatBajaRaCorrelativo() == null || comp.getSunatBajaRaCorrelativo().isBlank()) {
            comp.setSunatBajaRaCorrelativo(formatBajaCorrelativo(comp.getId()));
            cambiado = true;
        }
        if (cambiado) {
            comprobanteVentaRepository.save(comp);
        }
    }

    private String buildBajaSerie(LocalDate issueDate) {
        LocalDate fecha = issueDate != null ? issueDate : LocalDate.now(ZONA_LIMA);
        return "RA-" + fecha.format(BAJA_ID_FORMAT);
    }

    private String formatBajaCorrelativo(Long id) {
        if (id == null) {
            return "001";
        }
        String value = String.valueOf(id);
        if (value.length() < 3) {
            return String.format("%03d", Long.parseLong(value));
        }
        return value;
    }

    private LocalDate resolveIssueDate(ComprobanteVenta comp) {
        if (comp != null && comp.getSunatBajaRaSerie() != null && comp.getSunatBajaRaSerie().startsWith("RA-")) {
            String raw = comp.getSunatBajaRaSerie().substring(3);
            if (raw.length() >= 8) {
                try {
                    return LocalDate.parse(raw.substring(0, 8), BAJA_ID_FORMAT);
                } catch (Exception ignored) {
                    // fall through
                }
            }
        }
        if (comp != null && comp.getFechaEnvioBaja() != null) {
            return comp.getFechaEnvioBaja().toLocalDate();
        }
        return LocalDate.now(ZONA_LIMA);
    }

    private LocalDate resolveReferenceDate(ComprobanteVenta comp, LocalDate fallback) {
        LocalDateTime fechaEmision = comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision();
        if (fechaEmision != null) {
            return fechaEmision.toLocalDate();
        }
        return fallback != null ? fallback : LocalDate.now(ZONA_LIMA);
    }

    private String buildBaseName(String voidedId) {
        String ruc = sunatProperties.getRuc();
        if (ruc == null || ruc.isBlank()) {
            throw new IllegalStateException("Falta sunat.ruc");
        }
        return ruc + "-" + voidedId;
    }

    private String buildBaseNameBaja(ComprobanteVenta comp) {
        return buildBaseName(buildBajaId(comp));
    }

    private XmlSigner.SignedXmlResult buildSignedXml(String xml, String certPathResolved) {
        if (!sunatProperties.isMock()) {
            return xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
        }
        if (certPathResolved != null) {
            try {
                return xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
            } catch (IllegalStateException ex) {
                log.warn("[BAJA_SUNAT] Mock: no se pudo firmar XML, se usara XML sin firma");
            }
        }
        return new XmlSigner.SignedXmlResult(xml, "MOCK");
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
        Path cwdPath = Path.of(trimmed);
        if (Files.exists(cwdPath)) {
            return cwdPath.toString();
        }
        try {
            return new org.springframework.core.io.ClassPathResource(trimmed).getFile().getAbsolutePath();
        } catch (Exception ex) {
            throw new IllegalStateException("No se encontró certificado PFX", ex);
        }
    }

    private boolean isPendiente(String statusCode) {
        return "98".equals(statusCode);
    }

    private boolean isAceptada(String statusCode) {
        return "0".equals(statusCode);
    }

    private String acortar(String mensaje) {
        if (mensaje == null) {
            return null;
        }
        String trimmed = mensaje.trim();
        if (trimmed.length() <= 255) {
            return trimmed;
        }
        return trimmed.substring(0, 255);
    }

    protected SunatSoapClient.SoapStatusResult consultarEstadoSunat(String traceId, String ticket) {
        if (sunatProperties.isMock()) {
            return new SunatSoapClient.SoapStatusResult("0", "Simulado", null, null, null);
        }
        String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
        return soapClient.getStatusWithTrace(
                traceId,
                sunatProperties.getUrl(),
                username,
                sunatProperties.getClave(),
                ticket);
    }

    private void registrarMovimientosBaja(ComprobanteVenta comp, Usuario usuario, String motivoBaja) {
        List<MovimientoStock> movimientosVenta = movimientoStockRepository.findByComprobanteVentaId(comp.getId());
        if (movimientosVenta.isEmpty()) {
            throw new IllegalStateException("No se encontraron movimientos de venta para revertir");
        }
        String motivoTexto = motivoBaja != null ? motivoBaja.trim() : "";
        if (motivoTexto.length() > 255) {
            motivoTexto = motivoTexto.substring(0, 255);
        }
        String detalleBase = "BAJA SUNAT: " + (motivoTexto.isBlank() ? "-" : motivoTexto);
        if (detalleBase.length() > 255) {
            detalleBase = detalleBase.substring(0, 255);
        }
        int elegibles = 0;
        for (MovimientoStock mov : movimientosVenta) {
            Long tipoMovimientoId = mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getId() : null;
            if (mov.getEstado() != EstadoMovimiento.APROBADO || tipoMovimientoId == null || tipoMovimientoId != 5L) {
                continue;
            }
            elegibles += 1;
            Long productoId = mov.getProducto() != null ? mov.getProducto().getId() : null;
            Long almacenId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
            if (productoId == null || almacenId == null) {
                continue;
            }
            if (movimientoStockRepository.existsByComprobanteVentaIdAndTipoMovimientoIdAndProductoIdAndAlmacenId(
                    comp.getId(), 6L, productoId, almacenId)) {
                log.info("[BAJA_STOCK_IDEMPOTENTE] compId={} prodId={} almacenId={} reason=ya_registrado",
                        comp.getId(), productoId, almacenId);
                continue;
            }
            MovimientoRequest req = new MovimientoRequest();
            req.setProductoId(productoId);
            req.setAlmacenId(almacenId);
            req.setTipoMovimientoId(6L);
            req.setCantidad(mov.getCantidad());
            req.setMotivo("BAJA SUNAT");
            req.setDetalle(detalleBase);
            req.setSalida(false);
            try {
                var kardex = movimientoStockService.registrarMovimiento(req);
                movimientoStockService.aprobarMovimiento(kardex.getId(), req.getMotivo());
                movimientoStockRepository.findById(kardex.getId()).ifPresent(ms -> {
                    ms.setComprobanteVenta(comp);
                    ms.setDocumentoTipo(comp.getTipo() != null ? comp.getTipo().name() : null);
                    ms.setDocumentoId(comp.getId());
                    movimientoStockRepository.save(ms);
                });
                log.info("[BAJA_STOCK_RETROCEDER] compId={} movId={} prodId={} almacenId={}",
                        comp.getId(), kardex.getId(), productoId, almacenId);
            } catch (org.springframework.dao.DataIntegrityViolationException ex) {
                log.info("[BAJA_STOCK_IDEMPOTENTE] compId={} prodId={} almacenId={} reason=unique_key",
                        comp.getId(), productoId, almacenId);
            }
        }
        if (elegibles == 0) {
            throw new IllegalStateException("No se encontraron movimientos aprobados para revertir");
        }
    }

    private String guardarEvidenciaBajaAceptada(ComprobanteVenta comp, byte[] cdrZip, String traceId) {
        if (comp == null) {
            return null;
        }
        String raid = buildBajaId(comp);
        if (raid == null || raid.isBlank()) {
            log.warn("[BAJA_SUNAT_EVIDENCIA] traceId={} compId={} msg=raid_vacio", traceId, comp.getId());
            return null;
        }
        try {
            String motivo = buildMotivoConCodigo(comp.getMotivoBaja(), comp.getSunatBajaMotivoCodigo());
            LocalDate issueDate = resolveIssueDate(comp);
            LocalDate referenceDate = resolveReferenceDate(comp, issueDate);
            String xml = voidedBuilder.buildVoidedDocumentsXml(comp, raid, referenceDate, issueDate, motivo);
            String certPathResolved = null;
            if (!sunatProperties.isMock()) {
                certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
            }
            XmlSigner.SignedXmlResult signed = buildSignedXml(xml, certPathResolved);
            String baseName = buildBaseName(raid);
            byte[] zipBytes = zipUtil.zip(baseName + ".xml",
                    signed.getXmlFirmado().getBytes(StandardCharsets.UTF_8));
            SunatEvidenceWriter.SaveResult result = evidenceWriter.saveIfAcceptedWithResult(traceId, "baja", raid, true,
                    signed.getXmlFirmado(), zipBytes, cdrZip, sunatProperties.getEvidence());
            if (result.hasErrors()) {
                log.warn("[SUNAT_EVIDENCE_BAJA] traceId={} compId={} raid={} errors={}",
                        traceId, comp.getId(), raid, String.join("; ", result.getErrors()));
                return "SUNAT aceptada pero fallo la evidencia en S3";
            }
        } catch (Exception ex) {
            log.warn("[SUNAT_EVIDENCE_BAJA] traceId={} compId={} raid={} error={}",
                    traceId, comp.getId(), raid, ex.getMessage());
            return "SUNAT aceptada pero no se pudo guardar evidencia";
        }
        return null;
    }

    private void registrarErrorBaja(ComprobanteVenta comp, String detalle) {
        if (comp == null || comp.getId() == null) {
            return;
        }
        String resumen = acortar(detalle);
        comp.setSunatBajaMensaje(resumen);
        try {
            comprobanteVentaRepository.save(comp);
        } catch (Exception ex) {
            log.warn("[BAJA_SUNAT_ERROR_SAVE] compId={} msg={}", comp.getId(), ex.getMessage());
        }
    }

    private String construirDetalleError(Exception ex) {
        if (ex instanceof SunatSoapFaultException) {
            return acortar(ex.getMessage());
        }
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        String message = root.getMessage();
        if (message == null || message.isBlank()) {
            return acortar(root.getClass().getSimpleName());
        }
        return acortar(message);
    }

    private void validarXmlBasico(String xml, String voidedId, LocalDate referenceDate, LocalDate issueDate,
            ComprobanteVenta comp, UblVoidedDocumentsXmlBuilder.VoidedLineInfo lineInfo) {
        if (xml == null || xml.isBlank()) {
            throw new IllegalStateException("XML de baja vacío");
        }
        if (!xml.contains("urn:sunat:names:specification:ubl:peru:schema:xsd:VoidedDocuments-1")) {
            throw new IllegalStateException("Namespace VoidedDocuments inválido");
        }
        if (!xml.contains("<cbc:CustomizationID>1.0</cbc:CustomizationID>")) {
            throw new IllegalStateException("CustomizationID inválido");
        }
        if (!xml.contains("<cbc:UBLVersionID>2.0</cbc:UBLVersionID>")) {
            throw new IllegalStateException("UBLVersionID inválido");
        }
        if (voidedId != null && !xml.contains("<cbc:ID>" + voidedId + "</cbc:ID>")) {
            throw new IllegalStateException("ID de baja inválido");
        }
        if (referenceDate != null
                && !xml.contains("<cbc:ReferenceDate>" + referenceDate + "</cbc:ReferenceDate>")) {
            throw new IllegalStateException("ReferenceDate inválido");
        }
        if (issueDate != null && !xml.contains("<cbc:IssueDate>" + issueDate + "</cbc:IssueDate>")) {
            throw new IllegalStateException("IssueDate inválido");
        }
        if (!xml.contains("sac:VoidedDocumentsLine")) {
            throw new IllegalStateException("VoidedDocumentsLine inválido");
        }
        String expectedTipo = lineInfo != null
                ? lineInfo.getDocumentTypeCode()
                : (comp != null && comp.getTipo() == com.factura.sistemafactura.entity.enums.TipoComprobanteVenta.FACTURA
                        ? "01"
                        : "03");
        String expectedSerie = lineInfo != null
                ? lineInfo.getDocumentSerialId()
                : (comp != null && comp.getSerie() != null ? comp.getSerie() : null);
        String expectedNumero = lineInfo != null
                ? lineInfo.getDocumentNumberId()
                : (comp != null && comp.getCorrelativo() != null ? String.valueOf(comp.getCorrelativo()) : null);

        if (!xml.contains("<cbc:DocumentTypeCode>" + expectedTipo + "</cbc:DocumentTypeCode>")) {
            throw new IllegalStateException("DocumentTypeCode inválido");
        }
        String ruc = emisorProperties.getRuc();
        if (ruc != null && !xml.contains("<cbc:CustomerAssignedAccountID>" + ruc + "</cbc:CustomerAssignedAccountID>")) {
            throw new IllegalStateException("CustomerAssignedAccountID inválido");
        }
        if (!xml.contains("<cbc:AdditionalAccountID>6</cbc:AdditionalAccountID>")) {
            throw new IllegalStateException("AdditionalAccountID inválido");
        }
        if (expectedSerie != null && !expectedSerie.isBlank()
                && !xml.contains("<sac:DocumentSerialID>" + expectedSerie + "</sac:DocumentSerialID>")) {
            throw new IllegalStateException("DocumentSerialID inválido");
        }
        if (expectedNumero != null && !expectedNumero.isBlank()
                && !xml.contains("<sac:DocumentNumberID>" + expectedNumero + "</sac:DocumentNumberID>")) {
            throw new IllegalStateException("DocumentNumberID inválido");
        }
        if (!xml.contains("<sac:VoidReasonDescription>")) {
            throw new IllegalStateException("VoidReasonDescription inválido");
        }
    }

    private void validarEmisor() {
        String ruc = emisorProperties != null ? emisorProperties.getRuc() : null;
        String razon = emisorProperties != null ? emisorProperties.getRazonSocial() : null;
        if (ruc == null || ruc.isBlank()) {
            throw new IllegalStateException("Falta RUC del emisor");
        }
        if (limpiarTexto(razon) == null) {
            throw new IllegalStateException("Falta razón social del emisor");
        }
    }

    private String limpiarTexto(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim().replaceAll("[^\\x20-\\x7E]", "");
        return cleaned.isBlank() ? null : cleaned;
    }

    private void persistirXmlDebug(String xml, String baseName, String traceId) {
        if (xml == null || xml.isBlank()) {
            return;
        }
        String safeBase = baseName != null && !baseName.isBlank() ? baseName : "baja";
        String fileName = safeBase + "-" + traceId + ".xml";
        Path path = Path.of("/tmp", fileName);
        try {
            Files.writeString(path, xml, StandardCharsets.UTF_8);
            log.info("[BAJA_SUNAT_XML] traceId={} path={}", traceId, path);
        } catch (Exception ex) {
            log.warn("[BAJA_SUNAT_XML] traceId={} error={}", traceId, ex.getMessage());
        }
    }

    public SunatEvidencePayload obtenerCdrBaja(Long id, String traceId) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getSunatBajaEstado() != SunatEstado.ACEPTADA) {
            throw new IllegalStateException("La baja aun no fue aceptada por SUNAT");
        }
        String raid = buildBajaId(comp);
        String key = evidenceKeyResolver.buildCdrZipKey("baja", raid);
        return evidenceWriter.fetchByKey(traceId, "baja", key);
    }

    public SunatEvidencePayload obtenerXmlBaja(Long id, String traceId) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        String raid = buildBajaId(comp);
        String key = evidenceKeyResolver.buildSentXmlKey("baja", raid);
        return evidenceWriter.fetchByKey(traceId, "baja", key);
    }

    public SunatEvidencePayload obtenerZipBaja(Long id, String traceId) {
        ComprobanteVenta comp = comprobanteVentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        String raid = buildBajaId(comp);
        String key = evidenceKeyResolver.buildSentZipKey("baja", raid);
        return evidenceWriter.fetchByKey(traceId, "baja", key);
    }

    private ComprobanteBajaSunatResponse mapearRespuesta(ComprobanteVenta comp) {
        ComprobanteBajaSunatResponse resp = new ComprobanteBajaSunatResponse();
        resp.setId(comp.getId());
        resp.setNumero(comp.getNumero());
        resp.setTipo(comp.getTipo());
        resp.setEstado(comp.getEstado());
        resp.setSunatBajaEstado(comp.getSunatBajaEstado());
        resp.setSunatBajaTicket(comp.getSunatBajaTicket());
        resp.setSunatBajaMensaje(comp.getSunatBajaMensaje());
        resp.setFechaEnvioBaja(comp.getFechaEnvioBaja());
        resp.setFechaRespuestaBaja(comp.getFechaRespuestaBaja());
        return resp;
    }

    private Path resolveEvidenceDir(ComprobanteVenta comp, SunatProperties.EvidenceProperties evidence) {
        if (evidence == null || !evidence.isEnabled()) {
            return null;
        }
        String serie = comp.getSerie() != null ? comp.getSerie() : "NO_SERIE";
        int correlativo = comp.getCorrelativo() != null ? comp.getCorrelativo() : 0;
        String carpeta = serie + "-" + String.format("%08d", correlativo);
        Path dir = resolveEvidenceRoot(evidence).resolve(carpeta);
        try {
            Files.createDirectories(dir);
        } catch (Exception ex) {
            log.warn("[BAJA_SUNAT_EVIDENCIA] No se pudo crear carpeta: {}", dir);
        }
        return dir;
    }

    private Path resolveEvidenceRoot(SunatProperties.EvidenceProperties evidence) {
        String root = evidence != null ? evidence.getDir() : null;
        if (root == null || root.isBlank()) {
            root = "sunat-evidencias";
        }
        return Path.of(root);
    }

    private void saveEvidenceText(Path dir, String filename, String content) {
        if (content == null) {
            return;
        }
        saveEvidenceBytes(dir, filename, content.getBytes(StandardCharsets.UTF_8));
    }

    private void saveEvidenceBytes(Path dir, String filename, byte[] data) {
        if (dir == null || filename == null || data == null) {
            return;
        }
        Path target = dir.resolve(filename);
        try {
            Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[BAJA_SUNAT_EVIDENCIA] Guardado {}", target);
        } catch (Exception ex) {
            log.warn("[BAJA_SUNAT_EVIDENCIA] No se pudo guardar {}: {}", target, ex.getMessage());
        }
    }

    private Path resolveEvidencePath(Path dir, String filename) {
        if (dir == null || filename == null) {
            return null;
        }
        Path path = dir.resolve(filename);
        return Files.exists(path) ? path : null;
    }

    private boolean shouldSaveEvidence(SunatProperties.EvidenceProperties evidence, boolean flag) {
        if (evidence == null || !evidence.isEnabled()) {
            return false;
        }
        return flag;
    }

    private boolean needsBajaEvidenceUpload(ComprobanteVenta comp, SunatProperties.EvidenceProperties evidence) {
        if (comp == null || evidence == null || !evidence.isEnabled()) {
            return false;
        }
        String raid = buildBajaId(comp);
        if (raid == null || raid.isBlank()) {
            return false;
        }
        boolean missing = false;
        if (evidence.isSaveSigned()) {
            String key = evidenceKeyResolver.buildSentXmlKey("baja", raid);
            missing = missing || !evidenceWriter.exists(key);
        }
        if (evidence.isSaveZip()) {
            String key = evidenceKeyResolver.buildSentZipKey("baja", raid);
            missing = missing || !evidenceWriter.exists(key);
        }
        if (evidence.isSaveCdr()) {
            String key = evidenceKeyResolver.buildCdrZipKey("baja", raid);
            missing = missing || !evidenceWriter.exists(key);
        }
        return missing;
    }

    private Usuario obtenerUsuarioActual() {
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof com.factura.sistemafactura.config.security.CustomUserDetails) {
            Usuario usuario = ((com.factura.sistemafactura.config.security.CustomUserDetails) principal).getUsuario();
            if (usuario != null && usuario.getId() != null) {
                return usuarioRepository.findById(usuario.getId()).orElse(usuario);
            }
            return usuario;
        }
        return null;
    }

    private Usuario crearReferenciaUsuario(Long id) {
        if (id == null) return null;
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }
}
