package com.factura.sistemafactura.integrations.nubefact.client;

import com.factura.sistemafactura.integrations.nubefact.config.NubefactProperties;
import com.factura.sistemafactura.integrations.nubefact.dto.NubefactFacturaResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

/**
 * Cliente HTTP para consumir la API de Nubefact.
 */
@Component
public class NubefactClient {

    private static final String AUTH_PREFIX = "Token token="; // prefijo requerido por Nubefact

    private final RestTemplate restTemplate = new RestTemplate(); // cliente HTTP
    private final NubefactProperties properties; // configuracion Nubefact

    // Crea el cliente con configuracion inyectada.
    public NubefactClient(NubefactProperties properties) {
        this.properties = properties;
    }

    // Envia el request a Nubefact y devuelve la respuesta.
    public NubefactFacturaResponse enviarFactura(Object request) {

        String url = requireValue(properties.getUrl(), "URL Nubefact no configurada");
        String token = requireValue(properties.getToken(), "Token Nubefact no configurado");
        String authHeader = normalizarToken(token);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", authHeader);

        HttpEntity<Object> entity = new HttpEntity<>(request, headers);

        try {
            ResponseEntity<NubefactFacturaResponse> response =
                restTemplate.postForEntity(
                    url,
                    entity,
                    NubefactFacturaResponse.class
                );

            return response.getBody();
        } catch (RestClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            throw new RuntimeException("Error Nubefact: " + (body == null ? ex.getMessage() : body), ex);
        } catch (RestClientException ex) {
            throw new RuntimeException("Error de conexion con Nubefact: " + ex.getMessage(), ex);
        }
    }

    // Valida que el valor exista y no sea vacio.
    private String requireValue(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException(message);
        }
        return value.trim();
    }

    // Agrega el prefijo al token si falta.
    private String normalizarToken(String token) {
        String trimmed = token.trim();
        if (trimmed.toLowerCase().startsWith(AUTH_PREFIX.toLowerCase())) {
            return trimmed;
        }
        return AUTH_PREFIX + trimmed;
    }
}
