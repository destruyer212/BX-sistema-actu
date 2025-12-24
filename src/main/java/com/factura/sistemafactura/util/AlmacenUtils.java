package com.factura.sistemafactura.util;

import com.factura.sistemafactura.entity.almacen.Almacen;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AlmacenUtils {

    private static final Pattern NUMERO_PATTERN = Pattern.compile("(\\d+)");

    private AlmacenUtils() {
        // utilidad estática
    }

    public static Integer extraerNumero(Almacen almacen) {
        if (almacen == null) {
            return null;
        }
        return extraerNumero(almacen.getNombre());
    }

    public static Integer extraerNumero(String nombre) {
        if (nombre == null) {
            return null;
        }
        Matcher matcher = NUMERO_PATTERN.matcher(nombre);
        if (matcher.find()) {
            try {
                return Integer.valueOf(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    public static String formatearNombre(Integer numero) {
        return "Almacén " + numero;
    }
}
