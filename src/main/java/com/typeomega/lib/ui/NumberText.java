package com.typeomega.lib.ui;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * Compact numbers for factory-scale screens: SI prefixes ({@code 1.25 M}, {@code 3.40 E}) up to yotta, then
 * scientific notation ({@code 1.20e27}). Works for {@code long}, {@code double} and {@link BigInteger}, so energy
 * networks past {@code Long.MAX_VALUE} read the same way as a single machine.
 */
public final class NumberText {

    private static final String[] PREFIXES = { "", "k", "M", "G", "T", "P", "E", "Z", "Y" };
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private NumberText() {}

    /** 950 -> "950"; 1_250_000 -> "1.25 M"; Long.MAX_VALUE -> "9.22 E". */
    public static String compact(long value) {
        return compact(BigInteger.valueOf(value));
    }

    public static String compact(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return Double.toString(value);
        return compact(new BigDecimal(value));
    }

    public static String compact(BigInteger value) {
        return compact(new BigDecimal(value));
    }

    /** Same as {@link #compact(BigInteger)} followed by a unit: {@code compact(2_000_000, "EU/t")} -> "2.00 MEU/t". */
    public static String compact(BigInteger value, String unit) {
        String text = compact(value);
        // EN: with a prefix the unit joins it ("2.00 MEU/t"); without one it needs its own space ("512 EU/t").
        // PT: com prefixo a unidade cola nele ("2.00 MEU/t"); sem prefixo precisa de espaço ("512 EU/t").
        // ZH: 有前缀时单位紧跟前缀（"2.00 MEU/t"），无前缀时需要空格（"512 EU/t"）。
        return text.contains(" ") ? text + unit : text + " " + unit;
    }

    private static String compact(BigDecimal value) {
        BigDecimal abs = value.abs();
        String sign = value.signum() < 0 ? "-" : "";
        if (abs.compareTo(THOUSAND) < 0) {
            return sign + abs.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        int index = 0;
        BigDecimal scaled = abs;
        while (scaled.compareTo(THOUSAND) >= 0 && index < PREFIXES.length - 1) {
            scaled = scaled.divide(THOUSAND);
            index++;
        }
        if (scaled.compareTo(THOUSAND) >= 0) {
            return sign + scientific(abs);
        }
        BigDecimal rounded = scaled.setScale(2, RoundingMode.HALF_UP);
        if (rounded.compareTo(THOUSAND) >= 0 && index < PREFIXES.length - 1) {
            rounded = rounded.divide(THOUSAND).setScale(2, RoundingMode.HALF_UP);
            index++;
        }
        return sign + rounded.toPlainString() + " " + PREFIXES[index];
    }

    /** 1.2e27 -> "1.20e27". */
    public static String scientific(BigDecimal value) {
        BigDecimal abs = value.abs();
        if (abs.signum() == 0) return "0";
        int exponent = abs.precision() - abs.scale() - 1;
        BigDecimal mantissa = abs.movePointLeft(exponent).setScale(2, RoundingMode.HALF_UP);
        if (mantissa.compareTo(BigDecimal.TEN) >= 0) {
            mantissa = mantissa.movePointLeft(1).setScale(2, RoundingMode.HALF_UP);
            exponent++;
        }
        return (value.signum() < 0 ? "-" : "") + mantissa.toPlainString() + "e" + exponent;
    }
}
