package com.factura.sistemafactura.config.web;

import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.TimeZone;

@Configuration
public class TimezoneConfig {

    private static final String ZONA_LIMA = "America/Lima";

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZONA_LIMA));
    }
}
