package com.factura.sistemafactura.sunat.util;

import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;

import java.util.Locale;

public final class SunatDocumentTypeResolver {

    public static final String DOC_FACTURA = "01";
    public static final String DOC_BOLETA = "03";

    private SunatDocumentTypeResolver() {
    }

    public static ResolvedDocumentType resolve(ComprobanteVenta comp) {
        TipoComprobanteVenta tipo = comp != null ? comp.getTipo() : null;
        TipoComprobanteVenta tipoSerie = resolveTipoFromSerie(comp != null ? comp.getSerie() : null);
        TipoComprobanteVenta efectivo = tipo != null ? tipo : tipoSerie;
        Source source = tipo != null ? Source.TIPO : (tipoSerie != null ? Source.SERIE : Source.NONE);
        boolean consistent = tipo == null || tipoSerie == null || tipo == tipoSerie;
        String code = resolveDocumentTypeCode(efectivo);
        return new ResolvedDocumentType(tipo, tipoSerie, efectivo, code, source, consistent);
    }

    public static String resolveDocumentTypeCode(ComprobanteVenta comp) {
        return resolve(comp).getDocumentTypeCode();
    }

    public static String resolveDocumentTypeCode(TipoComprobanteVenta tipo) {
        if (tipo == TipoComprobanteVenta.FACTURA) {
            return DOC_FACTURA;
        }
        if (tipo == TipoComprobanteVenta.BOLETA) {
            return DOC_BOLETA;
        }
        return "";
    }

    public static TipoComprobanteVenta resolveTipoFromSerie(String serie) {
        if (serie == null || serie.isBlank()) {
            return null;
        }
        String trimmed = serie.trim().toUpperCase(Locale.ROOT);
        char prefix = trimmed.charAt(0);
        if (prefix == 'F') {
            return TipoComprobanteVenta.FACTURA;
        }
        if (prefix == 'B') {
            return TipoComprobanteVenta.BOLETA;
        }
        return null;
    }

    public enum Source {
        TIPO,
        SERIE,
        NONE
    }

    public static final class ResolvedDocumentType {
        private final TipoComprobanteVenta tipo;
        private final TipoComprobanteVenta tipoSerie;
        private final TipoComprobanteVenta tipoEfectivo;
        private final String documentTypeCode;
        private final Source source;
        private final boolean consistent;

        private ResolvedDocumentType(TipoComprobanteVenta tipo,
                                     TipoComprobanteVenta tipoSerie,
                                     TipoComprobanteVenta tipoEfectivo,
                                     String documentTypeCode,
                                     Source source,
                                     boolean consistent) {
            this.tipo = tipo;
            this.tipoSerie = tipoSerie;
            this.tipoEfectivo = tipoEfectivo;
            this.documentTypeCode = documentTypeCode;
            this.source = source;
            this.consistent = consistent;
        }

        public TipoComprobanteVenta getTipo() {
            return tipo;
        }

        public TipoComprobanteVenta getTipoSerie() {
            return tipoSerie;
        }

        public TipoComprobanteVenta getTipoEfectivo() {
            return tipoEfectivo;
        }

        public String getDocumentTypeCode() {
            return documentTypeCode;
        }

        public Source getSource() {
            return source;
        }

        public boolean isConsistent() {
            return consistent;
        }

        public boolean isResolved() {
            return documentTypeCode != null && !documentTypeCode.isBlank();
        }
    }
}
