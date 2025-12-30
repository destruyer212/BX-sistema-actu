package com.factura.sistemafactura.importacion.util;

import com.factura.sistemafactura.importacion.dto.ImportacionErrorCodigo;
import com.factura.sistemafactura.importacion.exception.ImportacionCsvException;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CsvProductoParser {

    public static final char SEPARATOR = ';';

    private static final int DEFAULT_IDX_CATEGORIA = 1;
    private static final int DEFAULT_IDX_DESCRIPCION = 2;
    private static final int DEFAULT_IDX_COD_INVENTARIO = 3;
    private static final int DEFAULT_IDX_PRECIO_UNITARIO = 4;
    private static final int DEFAULT_IDX_PRECIO_COMPRA = 5;
    private static final int DEFAULT_IDX_PRECIO_MAYOR = 6;
    private static final int DEFAULT_IDX_ESTADO = 9;

    private static final Set<String> REQUIRED_HEADERS = Set.of(
            "desccategoria",
            "descripcion",
            "codinventario",
            "preciounitario",
            "preciocompra",
            "preciomayor"
    );

    public CsvParseResult parse(BufferedReader reader) throws IOException {
        List<CsvProductoRow> rows = new ArrayList<>();
        boolean headerProcessed = false;
        boolean headerDetected = false;
        Map<String, Integer> headerIndex = null;
        int lineNumber = 0;
        int fila = 0;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.trim().isEmpty()) {
                continue;
            }
            List<String> columns = CsvLineParser.parse(line, SEPARATOR);
            if (!columns.isEmpty()) {
                columns.set(0, stripBom(columns.get(0)));
            }
            if (!headerProcessed) {
                if (isHeader(columns)) {
                    headerDetected = true;
                    headerProcessed = true;
                    headerIndex = resolveHeaderIndex(columns);
                    continue;
                }
                headerProcessed = true;
            }
            fila++;
            rows.add(buildRow(columns, fila, lineNumber, headerDetected, headerIndex));
        }
        return new CsvParseResult(rows, fila, lineNumber, headerDetected);
    }

    private CsvProductoRow buildRow(List<String> columns, int fila, int lineNumber,
                                    boolean headerDetected, Map<String, Integer> headerIndex) {
        CsvProductoRow row = new CsvProductoRow();
        row.setFila(fila);
        row.setLinea(lineNumber);
        if (headerDetected && headerIndex != null) {
            row.setCategoria(raw(columns, headerIndex.get("desccategoria")));
            row.setDescripcion(raw(columns, headerIndex.get("descripcion")));
            row.setCodigoInventario(raw(columns, headerIndex.get("codinventario")));
            row.setPrecioUnitario(raw(columns, headerIndex.get("preciounitario")));
            row.setPrecioCompra(raw(columns, headerIndex.get("preciocompra")));
            row.setPrecioMayor(raw(columns, headerIndex.get("preciomayor")));
            row.setPrecioR(raw(columns, headerIndex.get("precior")));
            row.setEstado(raw(columns, headerIndex.get("estado")));
            return row;
        }
        row.setCategoria(raw(columns, DEFAULT_IDX_CATEGORIA));
        row.setDescripcion(raw(columns, DEFAULT_IDX_DESCRIPCION));
        row.setCodigoInventario(raw(columns, DEFAULT_IDX_COD_INVENTARIO));
        row.setPrecioUnitario(raw(columns, DEFAULT_IDX_PRECIO_UNITARIO));
        row.setPrecioCompra(raw(columns, DEFAULT_IDX_PRECIO_COMPRA));
        row.setPrecioMayor(raw(columns, DEFAULT_IDX_PRECIO_MAYOR));
        row.setPrecioR("");
        row.setEstado(raw(columns, DEFAULT_IDX_ESTADO));
        return row;
    }

    private String raw(List<String> columns, Integer idx) {
        if (idx == null || idx < 0 || idx >= columns.size()) {
            return "";
        }
        return columns.get(idx);
    }

    private boolean isHeader(List<String> columns) {
        int hits = 0;
        for (String value : columns) {
            String canonical = resolveCanonicalHeader(normalizeHeader(value));
            if (canonical != null && REQUIRED_HEADERS.contains(canonical)) {
                hits++;
            }
        }
        return hits >= 2;
    }

    private Map<String, Integer> resolveHeaderIndex(List<String> columns) {
        Map<String, Integer> headerIndex = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            String canonical = resolveCanonicalHeader(normalizeHeader(columns.get(i)));
            if (canonical != null && !headerIndex.containsKey(canonical)) {
                headerIndex.put(canonical, i);
            }
        }
        Set<String> missing = new HashSet<>(REQUIRED_HEADERS);
        missing.removeAll(headerIndex.keySet());
        if (!missing.isEmpty()) {
            String campos = String.join(",", missing);
            throw new ImportacionCsvException(
                    ImportacionErrorCodigo.COLUMNA_FALTANTE,
                    campos,
                    "Faltan columnas requeridas: " + campos
            );
        }
        return headerIndex;
    }

    private String resolveCanonicalHeader(String normalized) {
        if (normalized == null || normalized.isEmpty()) {
            return null;
        }
        switch (normalized) {
            case "desccategoria":
            case "categoria":
                return "desccategoria";
            case "descripcion":
                return "descripcion";
            case "codinventario":
            case "codigoinventario":
                return "codinventario";
            case "preciounitario":
                return "preciounitario";
            case "preciocompra":
                return "preciocompra";
            case "preciomayor":
                return "preciomayor";
            case "precior":
            case "precio_r":
                return "precior";
            case "id":
                return "id";
            case "estado":
                return "estado";
            default:
                return null;
        }
    }

    private String normalizeHeader(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = stripBom(value.trim()).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(trimmed.length());
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == ' ' || c == '_' || c == '-') {
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private String stripBom(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (value.charAt(0) == '\uFEFF') {
            return value.substring(1);
        }
        return value;
    }

    public static class CsvParseResult {
        private final List<CsvProductoRow> rows;
        private final int totalFilas;
        private final int totalLineas;
        private final boolean headerDetected;

        public CsvParseResult(List<CsvProductoRow> rows, int totalFilas, int totalLineas, boolean headerDetected) {
            this.rows = rows;
            this.totalFilas = totalFilas;
            this.totalLineas = totalLineas;
            this.headerDetected = headerDetected;
        }

        public List<CsvProductoRow> getRows() {
            return rows;
        }

        public int getTotalFilas() {
            return totalFilas;
        }

        public int getTotalLineas() {
            return totalLineas;
        }

        public boolean isHeaderDetected() {
            return headerDetected;
        }
    }

    public static class CsvProductoRow {
        private int fila;
        private int linea;
        private String categoria;
        private String descripcion;
        private String codigoInventario;
        private String precioUnitario;
        private String precioCompra;
        private String precioMayor;
        private String precioR;
        private String estado;

        public int getFila() {
            return fila;
        }

        public void setFila(int fila) {
            this.fila = fila;
        }

        public int getLinea() {
            return linea;
        }

        public void setLinea(int linea) {
            this.linea = linea;
        }

        public String getCategoria() {
            return categoria;
        }

        public void setCategoria(String categoria) {
            this.categoria = categoria;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getCodigoInventario() {
            return codigoInventario;
        }

        public void setCodigoInventario(String codigoInventario) {
            this.codigoInventario = codigoInventario;
        }

        public String getPrecioUnitario() {
            return precioUnitario;
        }

        public void setPrecioUnitario(String precioUnitario) {
            this.precioUnitario = precioUnitario;
        }

        public String getPrecioCompra() {
            return precioCompra;
        }

        public void setPrecioCompra(String precioCompra) {
            this.precioCompra = precioCompra;
        }

        public String getPrecioMayor() {
            return precioMayor;
        }

        public void setPrecioMayor(String precioMayor) {
            this.precioMayor = precioMayor;
        }

        public String getPrecioR() {
            return precioR;
        }

        public void setPrecioR(String precioR) {
            this.precioR = precioR;
        }

        public String getEstado() {
            return estado;
        }

        public void setEstado(String estado) {
            this.estado = estado;
        }
    }
}
