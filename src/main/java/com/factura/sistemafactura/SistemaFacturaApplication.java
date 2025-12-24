package com.factura.sistemafactura;

import com.factura.sistemafactura.config.properties.GuiaRemisionProperties;
import com.factura.sistemafactura.config.properties.EmisorProperties;
import com.factura.sistemafactura.config.properties.SunatProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({SunatProperties.class, EmisorProperties.class, GuiaRemisionProperties.class})
public class SistemaFacturaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SistemaFacturaApplication.class, args);
    }
}
