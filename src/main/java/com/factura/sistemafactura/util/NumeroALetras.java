package com.factura.sistemafactura.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class NumeroALetras {

    private static final String[] UNIDADES = {
            "", "UNO", "DOS", "TRES", "CUATRO", "CINCO",
            "SEIS", "SIETE", "OCHO", "NUEVE"
    };

    private static final String[] DECENAS = {
            "", "DIEZ", "VEINTE", "TREINTA", "CUARENTA",
            "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"
    };

    private static final String[] CENTENAS = {
            "", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS",
            "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS",
            "OCHOCIENTOS", "NOVECIENTOS"
    };

    public static String convertir(BigDecimal monto) {

        if (monto == null) {
            return "CERO SOLES";
        }

        monto = monto.setScale(2, RoundingMode.HALF_UP);

        long parteEntera = monto.longValue();
        int centimos = monto
                .remainder(BigDecimal.ONE)
                .movePointRight(2)
                .intValue();

        return convertirEntero(parteEntera)
                + " CON "
                + String.format("%02d", centimos)
                + "/100 SOLES";
    }

    private static String convertirEntero(long numero) {

        if (numero == 0) return "CERO";
        if (numero == 100) return "CIEN";

        StringBuilder texto = new StringBuilder();

        int millones = (int) (numero / 1_000_000);
        int miles = (int) ((numero / 1_000) % 1_000);
        int resto = (int) (numero % 1_000);

        if (millones > 0) {
            texto.append(
                    millones == 1 ? "UN MILLÓN " :
                            convertirGrupo(millones) + " MILLONES "
            );
        }

        if (miles > 0) {
            texto.append(
                    miles == 1 ? "MIL " :
                            convertirGrupo(miles) + " MIL "
            );
        }

        if (resto > 0) {
            texto.append(convertirGrupo(resto));
        }

        return texto.toString().trim();
    }

    private static String convertirGrupo(int n) {

        StringBuilder texto = new StringBuilder();

        int centenas = n / 100;
        int decenas = (n % 100) / 10;
        int unidades = n % 10;

        if (centenas > 0) {
            texto.append(CENTENAS[centenas]).append(" ");
        }

        if (decenas == 1 && unidades > 0) {
            switch (unidades) {
                case 1: return texto + "ONCE";
                case 2: return texto + "DOCE";
                case 3: return texto + "TRECE";
                case 4: return texto + "CATORCE";
                case 5: return texto + "QUINCE";
            }
        }

        if (decenas > 1) {
            texto.append(DECENAS[decenas]);
            if (unidades > 0) texto.append(" Y ");
        }

        if (unidades > 0 && decenas != 1) {
            texto.append(UNIDADES[unidades]);
        }

        return texto.toString().trim();
    }
}
