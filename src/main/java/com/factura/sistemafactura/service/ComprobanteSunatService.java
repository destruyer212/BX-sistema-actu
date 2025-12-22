package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.ComprobanteSunatResponse;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.SunatEstado;
import com.factura.sistemafactura.exception.ValidationException;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.sunat.CdrParser;
import com.factura.sistemafactura.sunat.SunatProperties;
import com.factura.sistemafactura.sunat.SunatSoapClient;
import com.factura.sistemafactura.sunat.UblInvoiceXmlBuilder;
import com.factura.sistemafactura.sunat.XmlSigner;
import com.factura.sistemafactura.sunat.ZipUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class ComprobanteSunatService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final SunatProperties sunatProperties;
    private final UblInvoiceXmlBuilder xmlBuilder;
    private final XmlSigner xmlSigner;
    private final ZipUtil zipUtil;
    private final SunatSoapClient soapClient;
    private final CdrParser cdrParser;

    public ComprobanteSunatService(ComprobanteVentaRepository comprobanteVentaRepository,
                                   SunatProperties sunatProperties) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.sunatProperties = sunatProperties;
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
            throw new ValidationException(java.util.Map.of("estado", "El comprobante debe estar EMITIDA"));
        }
        if (comp.getSerie() == null || comp.getCorrelativo() == null) {
            throw new ValidationException(java.util.Map.of("numero", "El comprobante no tiene numeración"));
        }
        if (comp.getSunatEstado() == null) {
            comp.setSunatEstado(SunatEstado.PENDIENTE);
        }
        validarConfiguracion();
        comp.setFechaEnvioSunat(LocalDateTime.now(ZONA_LIMA));
        comprobanteVentaRepository.save(comp);

        try {
            String xml = xmlBuilder.buildInvoiceXml(comp, sunatProperties);
            XmlSigner.SignedXmlResult signed = xmlSigner.signXml(
                    xml, sunatProperties.getCertPath(), sunatProperties.getCertPassword());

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
        } catch (Exception ex) {
            comp.setFechaRespuestaSunat(LocalDateTime.now(ZONA_LIMA));
            comp.setSunatEstado(SunatEstado.RECHAZADA);
            comp.setSunatMensaje(acortar(ex.getMessage()));
        }

        ComprobanteVenta guardado = comprobanteVentaRepository.save(comp);
        return mapearRespuesta(guardado);
    }

    private boolean esAceptado(String responseCode) {
        if (responseCode == null) {
            return false;
        }
        return "0".equals(responseCode) || "0000".equals(responseCode);
    }

    private void validarConfiguracion() {
        if (sunatProperties.getUrl() == null || sunatProperties.getUrl().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.url", "URL SUNAT requerida"));
        }
        if (sunatProperties.getRuc() == null || sunatProperties.getRuc().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.ruc", "RUC SUNAT requerido"));
        }
        if (sunatProperties.getUsuario() == null || sunatProperties.getUsuario().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.usuario", "Usuario SUNAT requerido"));
        }
        if (sunatProperties.getClave() == null || sunatProperties.getClave().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.clave", "Clave SUNAT requerida"));
        }
        if (sunatProperties.getCertPath() == null || sunatProperties.getCertPath().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.cert.path", "Certificado PFX requerido"));
        }
        if (sunatProperties.getCertPassword() == null || sunatProperties.getCertPassword().isBlank()) {
            throw new ValidationException(java.util.Map.of("sunat.cert.password", "Password de certificado requerido"));
        }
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
