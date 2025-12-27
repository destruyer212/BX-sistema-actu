package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SunatEvidenceKeyResolver {

    private static final Logger log = LoggerFactory.getLogger(SunatEvidenceKeyResolver.class);
    private static final String SENT_DIR = "sent";
    private static final String CDR_DIR = "cdr";

    private final String prefix;
    private final String ruc;

    public SunatEvidenceKeyResolver(
            @Value("${aws.s3.prefix.sunat:}") String prefix,
            SunatProperties sunatProperties,
            EmisorProperties emisorProperties,
            Environment environment) {
        this.prefix = normalizePrefix(prefix);
        if (!StringUtils.hasText(this.prefix)) {
            throw new IllegalStateException("AWS S3 prefix SUNAT no configurado (aws.s3.prefix.sunat)");
        }
        this.ruc = resolveRuc(sunatProperties, emisorProperties);
        warnDeprecated(environment, "aws.s3.prefix.sunat.xml");
        warnDeprecated(environment, "aws.s3.prefix.sunat.unsigned");
    }

    public String getRuc() {
        return ruc;
    }

    public String buildDocId(String tipoDoc, String serie, Integer correlativo) {
        if (!StringUtils.hasText(tipoDoc) || !StringUtils.hasText(serie) || correlativo == null) {
            return null;
        }
        String tipo = tipoDoc.trim();
        String serieTrim = serie.trim();
        return tipo + "-" + serieTrim + "-" + String.format("%08d", correlativo);
    }

    public String buildRaid(String raSerie, String raCorrelativo) {
        if (!StringUtils.hasText(raSerie) || !StringUtils.hasText(raCorrelativo)) {
            return null;
        }
        return raSerie.trim() + "-" + raCorrelativo.trim();
    }

    public String buildSentXmlKey(String flow, String docId) {
        return buildKey(flow, docId, SENT_DIR, buildSentFilename(docId, "xml"));
    }

    public String buildSentZipKey(String flow, String docId) {
        return buildKey(flow, docId, SENT_DIR, buildSentFilename(docId, "zip"));
    }

    public String buildCdrZipKey(String flow, String docId) {
        return buildKey(flow, docId, CDR_DIR, buildCdrFilename(docId));
    }

    private String buildKey(String flow, String docId, String dir, String filename) {
        if (!StringUtils.hasText(flow) || !StringUtils.hasText(docId) || !StringUtils.hasText(dir)
                || !StringUtils.hasText(filename)) {
            return null;
        }
        return prefix + "/ruc-" + ruc + "/" + flow.trim() + "/" + docId.trim() + "/" + dir + "/" + filename;
    }

    private String buildSentFilename(String docId, String ext) {
        if (!StringUtils.hasText(docId) || !StringUtils.hasText(ext)) {
            return null;
        }
        return ruc + "-" + docId.trim() + "." + ext;
    }

    private String buildCdrFilename(String docId) {
        if (!StringUtils.hasText(docId)) {
            return null;
        }
        return "R-" + ruc + "-" + docId.trim() + ".zip";
    }

    private String resolveRuc(SunatProperties sunatProperties, EmisorProperties emisorProperties) {
        String sunatRuc = sunatProperties != null ? sunatProperties.getRuc() : null;
        if (StringUtils.hasText(sunatRuc)) {
            return sunatRuc.trim();
        }
        String emisorRuc = emisorProperties != null ? emisorProperties.getRuc() : null;
        if (StringUtils.hasText(emisorRuc)) {
            return emisorRuc.trim();
        }
        throw new IllegalStateException("Falta RUC para evidencias SUNAT (sunat.ruc/emisor.ruc)");
    }

    private String normalizePrefix(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String normalized = value.trim().replace("\\", "/");
        normalized = normalized.replaceAll("/+", "/");
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private void warnDeprecated(Environment environment, String key) {
        if (environment == null || key == null) {
            return;
        }
        String value = environment.getProperty(key);
        if (StringUtils.hasText(value)) {
            log.warn("[SUNAT_EVIDENCE] Propiedad {} es deprecated, usar aws.s3.prefix.sunat", key);
        }
    }
}
