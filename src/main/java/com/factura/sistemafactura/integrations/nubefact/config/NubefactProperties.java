package com.factura.sistemafactura.integrations.nubefact.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Propiedades de configuracion para la integracion Nubefact.
 */
@Configuration
@ConfigurationProperties(prefix = "nubefact")
public class NubefactProperties {

    private String url; // endpoint base de Nubefact
    private String token; // token de autenticacion

    // Devuelve la URL configurada de Nubefact.
    public String getUrl() {
        return url;
    }

    // Asigna la URL configurada de Nubefact.
    public void setUrl(String url) {
        this.url = url;
    }

    // Devuelve el token configurado de Nubefact.
    public String getToken() {
        return token;
    }

    // Asigna el token configurado de Nubefact.
    public void setToken(String token) {
        this.token = token;
    }
}
