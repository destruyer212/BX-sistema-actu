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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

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

    public ComprobanteBajaSunatService(ComprobanteVentaRepository comprobanteVentaRepository,
            NotaCreditoRepository notaCreditoRepository,
            MovimientoStockRepository movimientoStockRepository,
            MovimientoStockService movimientoStockService,
            UsuarioRepository usuarioRepository,
            SunatProperties sunatProperties,
            EmisorProperties emisorProperties) {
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
    }

    @Transactional
    public ComprobanteBajaSunatResponse enviarBaja(Long id, String motivo, String codigo) {
        String motivoBaja = normalizarMotivo(motivo);
        validarMotivo(motivoBaja);
        ComprobanteVenta comp = comprobanteVentaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        validarComprobanteParaBaja(comp);
        if (comp.getSunatBajaEstado() == SunatEstado.PENDIENTE) {
            throw new IllegalStateException("La baja ya fue enviada a SUNAT.");
        }
        if (comp.getSunatBajaEstado() == SunatEstado.ACEPTADA) {
            throw new IllegalStateException("La baja ya fue aceptada por SUNAT.");
        }
        String razon = motivoBaja;
        if (codigo != null && !codigo.isBlank()) {
            razon = codigo.trim() + " - " + motivoBaja;
        }

        String voidedId = buildBajaId(comp);
        LocalDate issueDate = LocalDate.now(ZONA_LIMA);
        LocalDate referenceDate = resolveReferenceDate(comp, issueDate);
        String xml = voidedBuilder.buildVoidedDocumentsXml(comp, voidedId, referenceDate, issueDate, razon);
        String baseName = buildBaseName(voidedId);

        log.info("[BAJA_SUNAT_ENVIAR] compId={} numero={} motivo={}", comp.getId(), comp.getNumero(), motivoBaja);
        if (sunatProperties.isMock()) {
            String ticket = "MOCK-" + voidedId;
            comp.setSunatBajaTicket(ticket);
            comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
            comp.setSunatBajaMensaje("Simulado");
            comp.setFechaEnvioBaja(LocalDateTime.now(ZONA_LIMA));
            comp.setMotivoBaja(motivoBaja);
            comprobanteVentaRepository.save(comp);
            log.info("[BAJA_SUNAT_TICKET] compId={} ticket={}", comp.getId(), ticket);
            return mapearRespuesta(comp);
        }

        String certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        XmlSigner.SignedXmlResult signed = xmlSigner.signXml(xml, certPathResolved, sunatProperties.getCertPassword());
        byte[] zipBytes = zipUtil.zip(baseName + ".xml",
                signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));

        String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
        SunatSoapClient.SoapTicketResult soapResult = soapClient.sendSummaryWithTrace(
                sunatProperties.getUrl(),
                username,
                sunatProperties.getClave(),
                baseName + ".zip",
                zipBytes);

        String ticket = soapResult.getTicket();
        if (ticket == null || ticket.isBlank()) {
            throw new IllegalStateException("SUNAT no devolvió ticket de baja");
        }

        comp.setSunatBajaTicket(ticket);
        comp.setSunatBajaEstado(SunatEstado.PENDIENTE);
        comp.setSunatBajaMensaje("Enviado");
        comp.setFechaEnvioBaja(LocalDateTime.now(ZONA_LIMA));
        comp.setMotivoBaja(motivoBaja);
        comprobanteVentaRepository.save(comp);
        log.info("[BAJA_SUNAT_TICKET] compId={} ticket={}", comp.getId(), ticket);
        return mapearRespuesta(comp);
    }

    @Transactional
    public ComprobanteBajaSunatResponse consultarBaja(Long id) {
        ComprobanteVenta comp = comprobanteVentaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comp.getSunatBajaTicket() == null || comp.getSunatBajaTicket().isBlank()) {
            throw new IllegalStateException("No existe ticket de baja");
        }
        if (comp.getSunatBajaEstado() == SunatEstado.ACEPTADA
                && comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA) {
            log.debug("[BAJA_SUNAT_RESULT] compId={} estado=ACEPTADA reason=ya_aprobada", comp.getId());
            return mapearRespuesta(comp);
        }

        SunatSoapClient.SoapStatusResult statusResult = consultarEstadoSunat(comp.getSunatBajaTicket());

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
            log.info("[BAJA_SUNAT_RESULT] compId={} estado=PENDIENTE msg={}", comp.getId(), acortar(statusMessage));
            return mapearRespuesta(comp);
        }

        if (isAceptada(statusCode)) {
            comp.setSunatBajaEstado(SunatEstado.ACEPTADA);
            comp.setSunatBajaMensaje(acortar(statusMessage));
            comp.setFechaRespuestaBaja(now);

            if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
                comprobanteVentaRepository.save(comp);
                log.info("[BAJA_SUNAT_RESULT] compId={} estado=ACEPTADA skip=ya_anulado_nc", comp.getId());
                return mapearRespuesta(comp);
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
            log.info("[BAJA_SUNAT_RESULT] compId={} estado=ACEPTADA", comp.getId());
            return mapearRespuesta(comp);
        }

        comp.setSunatBajaEstado(SunatEstado.RECHAZADA);
        comp.setSunatBajaMensaje(acortar(statusMessage));
        comp.setFechaRespuestaBaja(now);
        comprobanteVentaRepository.save(comp);
        log.info("[BAJA_SUNAT_RESULT] compId={} estado=RECHAZADA msg={}", comp.getId(), acortar(statusMessage));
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

    private String buildBajaId(ComprobanteVenta comp) {
        String fecha = LocalDate.now(ZONA_LIMA).format(BAJA_ID_FORMAT);
        String correlativo = comp != null && comp.getId() != null
                ? String.valueOf(comp.getId())
                : "001";
        if (correlativo.length() < 3) {
            correlativo = String.format("%03d", Long.parseLong(correlativo));
        }
        return "RA-" + fecha + "-" + correlativo;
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

    protected SunatSoapClient.SoapStatusResult consultarEstadoSunat(String ticket) {
        if (sunatProperties.isMock()) {
            return new SunatSoapClient.SoapStatusResult("0", "Simulado", null, null, null);
        }
        String username = sunatProperties.getRuc() + sunatProperties.getUsuario();
        return soapClient.getStatusWithTrace(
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
