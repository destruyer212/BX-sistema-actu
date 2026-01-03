package com.factura.sistemafactura;

import com.factura.sistemafactura.config.properties.GuiaRemisionProperties;
import com.factura.sistemafactura.config.properties.EmisorProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({EmisorProperties.class, GuiaRemisionProperties.class})
public class SistemaFacturaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SistemaFacturaApplication.class, args);
    }
}
