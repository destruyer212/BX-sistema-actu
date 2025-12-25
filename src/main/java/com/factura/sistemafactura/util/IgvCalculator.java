package com.factura.sistemafactura.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class IgvCalculator {

    public static final BigDecimal DEFAULT_RATE = new BigDecimal("0.18");

    private IgvCalculator() {
    }

    public static Result calcIncluyeIgv(BigDecimal unitConIgv, int qty, BigDecimal igvRate) {
        BigDecimal rate = igvRate != null ? igvRate : DEFAULT_RATE;
        if (unitConIgv == null || qty <= 0) {
            return new Result(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal factor = BigDecimal.ONE.add(rate);
        BigDecimal totalLinea = unitConIgv.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal baseLinea = totalLinea.divide(factor, 2, RoundingMode.HALF_UP);
        BigDecimal igvLinea = totalLinea.subtract(baseLinea).setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitSinIgv = unitConIgv.divide(factor, 6, RoundingMode.HALF_UP);
        return new Result(unitSinIgv, baseLinea, igvLinea, totalLinea);
    }

    public static BigDecimal unitConIgvFromBase(BigDecimal baseLinea, int qty, BigDecimal igvRate) {
        if (baseLinea == null || qty <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal rate = igvRate != null ? igvRate : DEFAULT_RATE;
        BigDecimal unitSinIgv = baseLinea.divide(BigDecimal.valueOf(qty), 6, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(rate);
        return unitSinIgv.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    public static String toPlain(BigDecimal value) {
        return value != null ? value.toPlainString() : "null";
    }

    public static String toPlainScale(BigDecimal value) {
        return value != null ? value.toPlainString() + "(scale=" + value.scale() + ")" : "null";
    }

    public static final class Result {
        private final BigDecimal unitSinIgv;
        private final BigDecimal baseLinea;
        private final BigDecimal igvLinea;
        private final BigDecimal totalLinea;

        private Result(BigDecimal unitSinIgv, BigDecimal baseLinea, BigDecimal igvLinea, BigDecimal totalLinea) {
            this.unitSinIgv = unitSinIgv;
            this.baseLinea = baseLinea;
            this.igvLinea = igvLinea;
            this.totalLinea = totalLinea;
        }

        public BigDecimal getUnitSinIgv() {
            return unitSinIgv;
        }

        public BigDecimal getBaseLinea() {
            return baseLinea;
        }

        public BigDecimal getIgvLinea() {
            return igvLinea;
        }

        public BigDecimal getTotalLinea() {
            return totalLinea;
        }
    }
}
