package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SunatEvidenceWriterTest {

    @Test
    void saveIfAcceptedSkipsWhenRejected() {
        SunatEvidenceStore store = mock(SunatEvidenceStore.class);
        SunatEvidenceWriter writer = new SunatEvidenceWriter(store, buildResolver());
        SunatProperties.EvidenceProperties evidence = new SunatProperties.EvidenceProperties();
        evidence.setEnabled(true);

        writer.saveIfAccepted("t1", "emision", "01-F001-00000046", false,
                "XML", new byte[] {1}, new byte[] {2}, evidence);

        verifyNoInteractions(store);
    }

    @Test
    void saveIfAcceptedStoresWhenAccepted() {
        SunatEvidenceStore store = mock(SunatEvidenceStore.class);
        SunatEvidenceWriter writer = new SunatEvidenceWriter(store, buildResolver());
        SunatProperties.EvidenceProperties evidence = new SunatProperties.EvidenceProperties();
        evidence.setEnabled(true);
        evidence.setSaveSigned(true);
        evidence.setSaveZip(true);
        evidence.setSaveCdr(true);

        String docId = "01-F001-00000046";
        writer.saveIfAccepted("t2", "emision", docId, true,
                "XML", new byte[] {1}, new byte[] {2}, evidence);

        verify(store, times(1)).putBytes(eq("sunat/ruc-20600099999/emision/01-F001-00000046/sent/20600099999-01-F001-00000046.xml"),
                any(byte[].class),
                eq("application/xml"));
        verify(store, times(1)).putBytes(eq("sunat/ruc-20600099999/emision/01-F001-00000046/sent/20600099999-01-F001-00000046.zip"),
                any(byte[].class),
                eq("application/zip"));
        verify(store, times(1)).putBytes(eq("sunat/ruc-20600099999/emision/01-F001-00000046/cdr/R-20600099999-01-F001-00000046.zip"),
                any(byte[].class),
                eq("application/zip"));
    }

    private SunatEvidenceKeyResolver buildResolver() {
        SunatProperties sunatProperties = new SunatProperties();
        sunatProperties.setRuc("20600099999");
        EmisorProperties emisorProperties = new EmisorProperties();
        return new SunatEvidenceKeyResolver("sunat", sunatProperties, emisorProperties, new MockEnvironment());
    }
}
