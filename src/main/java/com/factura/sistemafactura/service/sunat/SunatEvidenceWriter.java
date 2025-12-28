package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.SunatProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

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
        saveIfOutcome(traceId, flow, docId, accepted, signedXml, zipBytes, cdrZip, evidence);
    }

    public SaveResult saveIfAcceptedWithResult(String traceId,
                                               String flow,
                                               String docId,
                                               boolean accepted,
                                               String signedXml,
                                               byte[] zipBytes,
                                               byte[] cdrZip,
                                               SunatProperties.EvidenceProperties evidence) {
        return saveIfOutcomeWithResult(traceId, flow, docId, accepted, signedXml, zipBytes, cdrZip, evidence);
    }

    public SaveResult saveIfOutcomeWithResult(String traceId,
                                              String flow,
                                              String docId,
                                              boolean shouldSave,
                                              String signedXml,
                                              byte[] zipBytes,
                                              byte[] cdrZip,
                                              SunatProperties.EvidenceProperties evidence) {
        SaveResult result = new SaveResult();
        if (!shouldSave) {
            return result;
        }
        if (evidence == null || !evidence.isEnabled()) {
            return result;
        }
        if (!StringUtils.hasText(docId)) {
            result.addError("docId_vacio");
            return result;
        }
        if (shouldSave(evidence.isSaveSigned()) && signedXml != null) {
            String key = keyResolver.buildSentXmlKey(flow, docId);
            saveWithResult(result, traceId, flow, key, signedXml.getBytes(java.nio.charset.StandardCharsets.UTF_8), CT_XML);
        }
        if (shouldSave(evidence.isSaveZip()) && zipBytes != null) {
            String key = keyResolver.buildSentZipKey(flow, docId);
            saveWithResult(result, traceId, flow, key, zipBytes, CT_ZIP);
        }
        if (shouldSave(evidence.isSaveCdr()) && cdrZip != null) {
            String key = keyResolver.buildCdrZipKey(flow, docId);
            saveWithResult(result, traceId, flow, key, cdrZip, CT_ZIP);
        }
        return result;
    }

    private void saveIfOutcome(String traceId,
                               String flow,
                               String docId,
                               boolean shouldSave,
                               String signedXml,
                               byte[] zipBytes,
                               byte[] cdrZip,
                               SunatProperties.EvidenceProperties evidence) {
        saveIfOutcomeWithResult(traceId, flow, docId, shouldSave, signedXml, zipBytes, cdrZip, evidence);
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

    public boolean exists(String key) {
        if (!StringUtils.hasText(key)) {
            return false;
        }
        try {
            return store.exists(key);
        } catch (Exception ex) {
            log.warn("[SUNAT_EVIDENCE_EXISTS_ERROR] key={} error={}", key, ex.getMessage());
            return false;
        }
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

    private void saveWithResult(SaveResult result, String traceId, String flow, String key, byte[] data, String contentType) {
        if (!StringUtils.hasText(key) || data == null) {
            return;
        }
        try {
            store.putBytes(key, data, contentType);
            result.addSaved(key);
            log.info("[SUNAT_EVIDENCE_SAVE] traceId={} flow={} key={} size={}", traceId, flow, key, data.length);
        } catch (Exception ex) {
            result.addError(key + ": " + ex.getMessage());
            log.warn("[SUNAT_EVIDENCE_SAVE_ERROR] traceId={} flow={} key={} error={}",
                    traceId, flow, key, ex.getMessage());
        }
    }

    private boolean shouldSave(boolean flag) {
        return flag;
    }

    public static class SaveResult {
        private final List<String> savedKeys = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        public void addSaved(String key) {
            if (key != null) {
                savedKeys.add(key);
            }
        }

        public void addError(String error) {
            if (error != null) {
                errors.add(error);
            }
        }

        public boolean hasErrors() {
            return !errors.isEmpty();
        }

        public List<String> getErrors() {
            return errors;
        }

        public List<String> getSavedKeys() {
            return savedKeys;
        }
    }
}
