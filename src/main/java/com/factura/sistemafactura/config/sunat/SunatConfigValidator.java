package com.factura.sistemafactura.config.sunat;

import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class SunatConfigValidator {

    private static final Logger log = LoggerFactory.getLogger(SunatConfigValidator.class);

    private final EmisorProperties emisorProperties;
    private final SunatProperties sunatProperties;

    public SunatConfigValidator(EmisorProperties emisorProperties, SunatProperties sunatProperties) {
        this.emisorProperties = emisorProperties;
        this.sunatProperties = sunatProperties;
    }

    @PostConstruct
    public void validate() {
        requireValue(emisorProperties.getRuc(), "emisor.ruc");
        requireValue(emisorProperties.getRazonSocial(), "emisor.razon-social");
        requireValue(emisorProperties.getDireccion(), "emisor.direccion");
        requireValue(emisorProperties.getUbigeo(), "emisor.ubigeo");
        requireValue(emisorProperties.getPais(), "emisor.pais");

        if (!sunatProperties.isMock()) {
            requireValue(sunatProperties.getUrl(), "sunat.url");
            requireValue(sunatProperties.getRuc(), "sunat.ruc");
            requireValue(sunatProperties.getUsuario(), "sunat.usuario");
            requireValue(sunatProperties.getClave(), "sunat.clave");
        }

        boolean evidenceEnabled = sunatProperties.getEvidence() != null && sunatProperties.getEvidence().isEnabled();
        log.info("[SUNAT-CONFIG] emisor.ruc={} emisor.razonSocial={} emisor.ubigeo={}",
                safe(emisorProperties.getRuc()),
                safe(emisorProperties.getRazonSocial()),
                safe(emisorProperties.getUbigeo()));
        log.info("[SUNAT-CONFIG] sunat.url={} sunat.ruc={} sunat.mock={} evidence.enabled={}",
                safe(sunatProperties.getUrl()),
                safe(sunatProperties.getRuc()),
                sunatProperties.isMock(),
                evidenceEnabled);

        logCertConfig();
    }

    private void requireValue(String value, String key) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Falta configurar " + key);
        }
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private void logCertConfig() {
        String certPath = sunatProperties.getCertPath();
        String certPathValue = certPath != null && !certPath.isBlank() ? certPath.trim() : null;
        boolean certPathPresent = certPathValue != null && !certPathValue.isBlank();
        boolean certExists = false;
        boolean certReadable = false;
        if (certPathPresent) {
            if (certPathValue.startsWith("classpath:")) {
                String resourcePath = certPathValue.substring("classpath:".length());
                ClassPathResource resource = new ClassPathResource(resourcePath);
                certExists = resource.exists();
                certReadable = resource.exists();
            } else {
                try {
                    Path path = Path.of(certPathValue);
                    certExists = Files.exists(path);
                    certReadable = Files.isReadable(path);
                } catch (Exception ex) {
                    certExists = false;
                    certReadable = false;
                }
            }
        }
        boolean certPasswordSet = sunatProperties.getCertPassword() != null
                && !sunatProperties.getCertPassword().isBlank();

        log.info("[SUNAT-CONFIG] mock={} certPath={} certExists={} certReadable={} certPasswordSet={}",
                sunatProperties.isMock(),
                certPathPresent ? certPathValue : "-",
                certExists,
                certReadable,
                certPasswordSet);
    }
}
