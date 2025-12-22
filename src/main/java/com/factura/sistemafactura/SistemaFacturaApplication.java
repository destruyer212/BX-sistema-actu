package com.factura.sistemafactura;

import com.factura.sistemafactura.config.GuiaRemisionProperties;
import com.factura.sistemafactura.sunat.EmisorProperties;
import com.factura.sistemafactura.sunat.SunatProperties;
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
