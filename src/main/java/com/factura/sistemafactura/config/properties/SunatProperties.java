package com.factura.sistemafactura.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sunat")
public class SunatProperties {
    private String url;
    private String ruc;
    private String usuario;
    private String clave;
    private String certPath;
    private String certPassword;
    private boolean mock;
    private String razonSocial;
    private String direccion;
    private String ubigeo;
    private String departamento;
    private String provincia;
    private String distrito;
    private DebugProperties debug = new DebugProperties();
    private EvidenceProperties evidence = new EvidenceProperties();

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getCertPath() {
        return certPath;
    }

    public void setCertPath(String certPath) {
        this.certPath = certPath;
    }

    public String getCertPassword() {
        return certPassword;
    }

    public void setCertPassword(String certPassword) {
        this.certPassword = certPassword;
    }

    public boolean isMock() {
        return mock;
    }

    public void setMock(boolean mock) {
        this.mock = mock;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getUbigeo() {
        return ubigeo;
    }

    public void setUbigeo(String ubigeo) {
        this.ubigeo = ubigeo;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getDistrito() {
        return distrito;
    }

    public void setDistrito(String distrito) {
        this.distrito = distrito;
    }

    public DebugProperties getDebug() {
        return debug;
    }

    public void setDebug(DebugProperties debug) {
        this.debug = debug;
    }

    public EvidenceProperties getEvidence() {
        return evidence;
    }

    public void setEvidence(EvidenceProperties evidence) {
        this.evidence = evidence;
    }

    public static class EvidenceProperties {
        private String dir = "sunat-evidencias";
        private boolean enabled = true;
        private boolean saveUnsigned = false;
        private boolean saveSigned = true;
        private boolean saveZip = true;
        private boolean saveCdr = true;

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isSaveUnsigned() {
            return saveUnsigned;
        }

        public void setSaveUnsigned(boolean saveUnsigned) {
            this.saveUnsigned = saveUnsigned;
        }

        public boolean isSaveSigned() {
            return saveSigned;
        }

        public void setSaveSigned(boolean saveSigned) {
            this.saveSigned = saveSigned;
        }

        public boolean isSaveZip() {
            return saveZip;
        }

        public void setSaveZip(boolean saveZip) {
            this.saveZip = saveZip;
        }

        public boolean isSaveCdr() {
            return saveCdr;
        }

        public void setSaveCdr(boolean saveCdr) {
            this.saveCdr = saveCdr;
        }
    }

    public static class DebugProperties {
        private boolean enabled;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
