package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.ComprobanteSunatResponse;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.SunatEstado;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.sunat.CdrParser;
import com.factura.sistemafactura.sunat.AddressInfo;
import com.factura.sistemafactura.sunat.EmisorProperties;
import com.factura.sistemafactura.sunat.SunatProperties;
import com.factura.sistemafactura.sunat.SunatSoapClient;
import com.factura.sistemafactura.sunat.SunatSoapFaultException;
import com.factura.sistemafactura.sunat.UblInvoiceXmlBuilder;
import com.factura.sistemafactura.sunat.XmlSigner;
import com.factura.sistemafactura.sunat.ZipUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class ComprobanteSunatService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Logger log = LoggerFactory.getLogger(ComprobanteSunatService.class);

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final SunatProperties sunatProperties;
    private final EmisorProperties emisorProperties;
    private final UbigeoResolverService ubigeoResolverService;
    private final UblInvoiceXmlBuilder xmlBuilder;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;

    public ComprobanteSunatService(ComprobanteVentaRepository comprobanteVentaRepository,
                                   SunatProperties sunatProperties,
                                   EmisorProperties emisorProperties,
                                   UbigeoResolverService ubigeoResolverService) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.sunatProperties = sunatProperties;
        this.emisorProperties = emisorProperties;
        this.ubigeoResolverService = ubigeoResolverService;
        this.xmlBuilder = new UblInvoiceXmlBuilder();
        this.xmlSigner = new XmlSigner();
        this.zipUtil = new ZipUtil();
        this.soapClient = new SunatSoapClient();
        this.cdrParser = new CdrParser();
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
        String certPathResolved = null;
        if (!sunatProperties.isMock()) {
            certPathResolved = resolveCertPathOrThrow(sunatProperties.getCertPath());
        }
        comp.setFechaEnvioSunat(LocalDateTime.now(ZONA_LIMA));
        comprobanteVentaRepository.save(comp);

        try {
            String xml = xmlBuilder.buildInvoiceXml(comp, emisorProperties, receptorAddress);
            if (sunatProperties.isMock()) {
                comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
                comp.setSunatHash("MOCK");
                comp.setSunatTicket(null);
                comp.setSunatMensaje("Simulado");
                comp.setSunatEstado(SunatEstado.ACEPTADA);
                ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
                return mapearRespuesta(guardado);
            }
            String certPath = resolveCertPathOrThrow(sunatProperties.getCertPath());
            XmlSigner.SignedXmlResult signed = xmlSigner.signXml(
                    xml, certPathResolved, sunatProperties.getCertPassword());

            String tipoDoc = comp.getTipo().name().equals("FACTURA") ? "01" : "03";
            String numero = comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
            String baseName = sunatProperties.getRuc() + "-" + tipoDoc + "-" + numero;
            byte[] zipBytes = zipUtil.zip(baseName + ".xml", signed.getXmlFirmado().getBytes(java.nio.charset.StandardCharsets.UTF_8));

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
                byte[] cdrXml = zipUtil.unzipFirst(cdrZip);
                CdrParser.CdrResponse cdr = cdrParser.parse(cdrXml);
                responseCode = cdr.getResponseCode();
                description = cdr.getDescription();
            }
            comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
            comp.setSunatHash(signed.getSignatureValue());
            comp.setSunatTicket(null);
            comp.setSunatMensaje(acortar(description));
            comp.setSunatEstado(esAceptado(responseCode) ? SunatEstado.ACEPTADA : SunatEstado.RECHAZADA);
        } catch (SunatSoapFaultException ex) {
            String fault = acortar(ex.getFaultString());
            log.warn("SUNAT SOAPFault: {}", fault);
            registrarErrorSunat(comp, "SOAPFault SUNAT: " + fault);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SOAPFault SUNAT: " + fault);
        } catch (IllegalStateException ex) {
            if (esErrorCertificado(ex)) {
                log.error("Error cargando certificado PFX");
                registrarErrorSunat(comp, "No se pudo cargar certificado");
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo cargar certificado");
            }
            if (esErrorFirmado(ex)) {
                log.error("Error firmando XML");
                registrarErrorSunat(comp, "Error al firmar XML");
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al firmar XML");
            }
            log.error("Error procesando SUNAT: {}", ex.getMessage());
            registrarErrorSunat(comp, "Error procesando SUNAT");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error procesando SUNAT");
        } catch (Exception ex) {
            if (esTimeout(ex)) {
                log.warn("Timeout conectando a SUNAT");
                registrarErrorSunat(comp, "Timeout conectando a SUNAT");
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Timeout conectando a SUNAT");
            }
            log.error("Error enviando SUNAT: {}", ex.getMessage());
            registrarErrorSunat(comp, "Error enviando a SUNAT");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error enviando a SUNAT");
        }

        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
        return mapearRespuesta(guardado);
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
                if (det.getPrecioUnitario() == null || det.getPrecioUnitario().signum() <= 0) {
                    faltantes.add("detalle[" + i + "].precio");
                }
                if (det.getTotal() == null || det.getTotal().signum() <= 0) {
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

    private String acortar(String mensaje) {
        if (mensaje == null) {
            return null;
        }
        String limpio = mensaje.replaceAll("\\s+", " ").trim();
        return limpio.length() > 255 ? limpio.substring(0, 255) : limpio;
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
}
