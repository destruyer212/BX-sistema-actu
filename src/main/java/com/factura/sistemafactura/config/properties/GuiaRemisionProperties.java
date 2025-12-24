package com.factura.sistemafactura.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "guia.remision")
public class GuiaRemisionProperties {

    private Partida partida = new Partida();

    public Partida getPartida() {
        return partida;
    }

    public void setPartida(Partida partida) {
        this.partida = partida;
    }

    public static class Partida {
        private String direccion;
        private Long departamentoId;
        private Long provinciaId;
        private Long distritoId;

        public String getDireccion() {
            return direccion;
        }

        public void setDireccion(String direccion) {
            this.direccion = direccion;
        }

        public Long getDepartamentoId() {
            return departamentoId;
        }

        public void setDepartamentoId(Long departamentoId) {
            this.departamentoId = departamentoId;
        }

        public Long getProvinciaId() {
            return provinciaId;
        }

        public void setProvinciaId(Long provinciaId) {
            this.provinciaId = provinciaId;
        }

        public Long getDistritoId() {
            return distritoId;
        }

        public void setDistritoId(Long distritoId) {
            this.distritoId = distritoId;
        }
    }
}
