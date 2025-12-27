package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.SunatProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SunatEvidenceWriter {

    private static final Logger log = LoggerFactory.getLogger(SunatEvidenceWriter.class);
    private static final String CT_XML = "application/xml";
    private static final String CT_ZIP = "application/zip";

    private final SunatEvidenceStore store;
    private final SunatEvidenceKeyResolver keyResolver;

    public SunatEvidenceWriter(SunatEvidenceStore store, SunatEvidenceKeyResolver keyResolver) {
        this.store = store;
        this.keyResolver = keyResolver;
    }

    public void saveIfAccepted(String traceId,
                               String flow,
                               String docId,
                               boolean accepted,
                               String signedXml,
                               byte[] zipBytes,
                               byte[] cdrZip,
                               SunatProperties.EvidenceProperties evidence) {
        if (!accepted) {
            return;
        }
        if (evidence == null || !evidence.isEnabled()) {
            return;
        }
        if (!StringUtils.hasText(docId)) {
            log.warn("[SUNAT_EVIDENCE_SAVE] traceId={} flow={} msg=docId_vacio", traceId, flow);
            return;
        }
        if (shouldSave(evidence.isSaveSigned()) && signedXml != null) {
            String key = keyResolver.buildSentXmlKey(flow, docId);
            putBytes(traceId, flow, key, signedXml.getBytes(java.nio.charset.StandardCharsets.UTF_8), CT_XML);
        }
        if (shouldSave(evidence.isSaveZip()) && zipBytes != null) {
            String key = keyResolver.buildSentZipKey(flow, docId);
            putBytes(traceId, flow, key, zipBytes, CT_ZIP);
        }
        if (shouldSave(evidence.isSaveCdr()) && cdrZip != null) {
            String key = keyResolver.buildCdrZipKey(flow, docId);
            putBytes(traceId, flow, key, cdrZip, CT_ZIP);
        }
    }

    public SunatEvidencePayload fetchByKey(String traceId, String flow, String key) {
        if (!StringUtils.hasText(key)) {
            return null;
        }
        if (!store.exists(key)) {
            log.warn("[SUNAT_EVIDENCE_MISSING] traceId={} flow={} key={}", traceId, flow, key);
            return null;
        }
        byte[] data = store.getBytes(key);
        log.info("[SUNAT_EVIDENCE_GET] traceId={} flow={} key={}", traceId, flow, key);
        return new SunatEvidencePayload(key, data);
    }

    private void putBytes(String traceId, String flow, String key, byte[] data, String contentType) {
        if (!StringUtils.hasText(key) || data == null) {
            return;
        }
        try {
            store.putBytes(key, data, contentType);
            log.info("[SUNAT_EVIDENCE_SAVE] traceId={} flow={} key={} size={}", traceId, flow, key, data.length);
        } catch (Exception ex) {
            log.warn("[SUNAT_EVIDENCE_SAVE_ERROR] traceId={} flow={} key={} error={}",
                    traceId, flow, key, ex.getMessage());
        }
    }

    private boolean shouldSave(boolean flag) {
        return flag;
    }
}
