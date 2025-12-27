package com.factura.sistemafactura.importacion.util;

import java.util.ArrayList;
import java.util.List;

public final class CsvLineParser {

    private CsvLineParser() {
    }

    public static List<String> parse(String line, char separator) {
        List<String> result = new ArrayList<>();
        if (line == null) {
            result.add("");
            return result;
        }
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
                continue;
            }
            if (c == separator && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        result.add(current.toString());
        return result;
    }
}
