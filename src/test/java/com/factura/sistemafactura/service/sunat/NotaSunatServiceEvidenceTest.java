package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaDebitoRepository;
import com.factura.sistemafactura.service.ubigeo.UbigeoResolverService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotaSunatServiceEvidenceTest {

    private NotaDebitoRepository notaDebitoRepository;
    private NotaSunatService service;
    private SunatEvidenceWriter evidenceWriter;
    private SunatEvidenceKeyResolver evidenceKeyResolver;

    @BeforeEach
    void setUp() {
        SunatProperties sunatProperties = new SunatProperties();
        EmisorProperties emisorProperties = new EmisorProperties();
        UbigeoResolverService ubigeoResolverService = mock(UbigeoResolverService.class);
        NotaCreditoRepository notaCreditoRepository = mock(NotaCreditoRepository.class);
        notaDebitoRepository = mock(NotaDebitoRepository.class);
        Environment environment = mock(Environment.class);
        evidenceWriter = mock(SunatEvidenceWriter.class);
        evidenceKeyResolver = mock(SunatEvidenceKeyResolver.class);

        service = new NotaSunatService(
                sunatProperties,
                emisorProperties,
                ubigeoResolverService,
                notaCreditoRepository,
                notaDebitoRepository,
                environment,
                evidenceWriter,
                evidenceKeyResolver);
    }

    @Test
    void fetchNotaDebitoEvidenceUsaFlowNotaDebito() {
        NotaDebito nota = new NotaDebito();
        nota.setId(10L);
        nota.setSerie("FD01");
        nota.setCorrelativo(7);

        when(notaDebitoRepository.findById(10L)).thenReturn(Optional.of(nota));
        when(evidenceKeyResolver.buildDocId("08", "FD01", 7)).thenReturn("08-FD01-00000007");
        when(evidenceKeyResolver.buildSentXmlKey("nota-debito", "08-FD01-00000007")).thenReturn("key");
        when(evidenceWriter.fetchByKey(eq("trace"), eq("nota-debito"), eq("key")))
                .thenReturn(new SunatEvidencePayload("key", new byte[] {1}));

        SunatEvidencePayload payload = service.fetchNotaDebitoEvidence(10L, NotaSunatService.EvidenceFile.SIGNED_XML, "trace");

        assertNotNull(payload);
        verify(evidenceWriter).fetchByKey(eq("trace"), eq("nota-debito"), eq("key"));
    }
}
