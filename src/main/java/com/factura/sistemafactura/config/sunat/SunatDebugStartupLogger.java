package com.factura.sistemafactura.config.sunat;

import com.factura.sistemafactura.config.properties.SunatProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Arrays;

@Component
public class SunatDebugStartupLogger {

    private static final Logger log = LoggerFactory.getLogger(SunatDebugStartupLogger.class);

    private final Environment environment;
    private final SunatProperties sunatProperties;

    public SunatDebugStartupLogger(Environment environment, SunatProperties sunatProperties) {
        this.environment = environment;
        this.sunatProperties = sunatProperties;
    }

    @PostConstruct
    public void logStartup() {
        String[] profiles = environment.getActiveProfiles();
        boolean debugEnabled = sunatProperties.getDebug() != null && sunatProperties.getDebug().isEnabled();
        log.info("[SUNAT] spring.profiles.active={}", Arrays.toString(profiles));
        log.info("[SUNAT] sunat.debug.enabled={}", debugEnabled);
    }
}
