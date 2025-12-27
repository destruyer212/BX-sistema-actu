package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SunatEvidenceKeyResolverTest {

    @Test
    void buildDocIdAndKeysAreDeterministic() {
        SunatProperties sunatProperties = new SunatProperties();
        sunatProperties.setRuc("20600099999");
        EmisorProperties emisorProperties = new EmisorProperties();

        SunatEvidenceKeyResolver resolver = new SunatEvidenceKeyResolver(
                "sunat",
                sunatProperties,
                emisorProperties,
                new MockEnvironment());

        String docId = resolver.buildDocId("01", "F001", 46);
        assertEquals("01-F001-00000046", docId);

        String key = resolver.buildSentXmlKey("emision", docId);
        assertEquals("sunat/ruc-20600099999/emision/01-F001-00000046/sent/20600099999-01-F001-00000046.xml", key);
    }

    @Test
    void buildRaidUsesSerieAndCorrelativo() {
        SunatProperties sunatProperties = new SunatProperties();
        sunatProperties.setRuc("20600099999");
        EmisorProperties emisorProperties = new EmisorProperties();

        SunatEvidenceKeyResolver resolver = new SunatEvidenceKeyResolver(
                "sunat",
                sunatProperties,
                emisorProperties,
                new MockEnvironment());

        String raid = resolver.buildRaid("RA-20251226", "052");
        assertEquals("RA-20251226-052", raid);

        String key = resolver.buildSentZipKey("baja", raid);
        assertEquals("sunat/ruc-20600099999/baja/RA-20251226-052/sent/20600099999-RA-20251226-052.zip", key);
    }
}
