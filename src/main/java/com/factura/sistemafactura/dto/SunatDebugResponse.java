package com.factura.sistemafactura.dto;

import java.time.LocalDateTime;
import java.util.Map;

public class SunatDebugResponse {
    private Map<String, Object> payloadResumen;
    private String signedXml;
    private String unsignedXml;
    private String evidenceDir;
    private ArchivosDisponibles archivosDisponibles;
    private String estadoSunat;
    private String codigoRespuesta;
    private String mensajeRespuesta;
    private LocalDateTime fechaEnvioSunat;
    private LocalDateTime fechaRespuestaSunat;
    private String ticket;

    public Map<String, Object> getPayloadResumen() {
        return payloadResumen;
    }

    public void setPayloadResumen(Map<String, Object> payloadResumen) {
        this.payloadResumen = payloadResumen;
    }

    public String getSignedXml() {
        return signedXml;
    }

    public void setSignedXml(String signedXml) {
        this.signedXml = signedXml;
    }

    public String getUnsignedXml() {
        return unsignedXml;
    }

    public void setUnsignedXml(String unsignedXml) {
        this.unsignedXml = unsignedXml;
    }

    public String getEvidenceDir() {
        return evidenceDir;
    }

    public void setEvidenceDir(String evidenceDir) {
        this.evidenceDir = evidenceDir;
    }

    public ArchivosDisponibles getArchivosDisponibles() {
        return archivosDisponibles;
    }

    public void setArchivosDisponibles(ArchivosDisponibles archivosDisponibles) {
        this.archivosDisponibles = archivosDisponibles;
    }

    public String getEstadoSunat() {
        return estadoSunat;
    }

    public void setEstadoSunat(String estadoSunat) {
        this.estadoSunat = estadoSunat;
    }

    public String getCodigoRespuesta() {
        return codigoRespuesta;
    }

    public void setCodigoRespuesta(String codigoRespuesta) {
        this.codigoRespuesta = codigoRespuesta;
    }

    public String getMensajeRespuesta() {
        return mensajeRespuesta;
    }

    public void setMensajeRespuesta(String mensajeRespuesta) {
        this.mensajeRespuesta = mensajeRespuesta;
    }

    public LocalDateTime getFechaEnvioSunat() {
        return fechaEnvioSunat;
    }

    public void setFechaEnvioSunat(LocalDateTime fechaEnvioSunat) {
        this.fechaEnvioSunat = fechaEnvioSunat;
    }

    public LocalDateTime getFechaRespuestaSunat() {
        return fechaRespuestaSunat;
    }

    public void setFechaRespuestaSunat(LocalDateTime fechaRespuestaSunat) {
        this.fechaRespuestaSunat = fechaRespuestaSunat;
    }

    public String getTicket() {
        return ticket;
    }

    public void setTicket(String ticket) {
        this.ticket = ticket;
    }

    public static class ArchivosDisponibles {
        private String signedXmlPath;
        private String zipPath;
        private String cdrZipPath;

        public String getSignedXmlPath() {
            return signedXmlPath;
        }

        public void setSignedXmlPath(String signedXmlPath) {
            this.signedXmlPath = signedXmlPath;
        }

        public String getZipPath() {
            return zipPath;
        }

        public void setZipPath(String zipPath) {
            this.zipPath = zipPath;
        }

        public String getCdrZipPath() {
            return cdrZipPath;
        }

        public void setCdrZipPath(String cdrZipPath) {
            this.cdrZipPath = cdrZipPath;
        }
    }
}
