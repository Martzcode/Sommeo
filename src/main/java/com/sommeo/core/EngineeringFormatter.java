package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

/**
 * Affichage des valeurs en notation ingénieur (mantisse entre 1 et 1000,
 * exposant multiple de 3) avec préfixes SI lorsque l'unité s'y prête.
 */
public final class EngineeringFormatter {

    private static final int SIGNIFICANT_DIGITS = 6;
    private static final MathContext DISPLAY = new MathContext(SIGNIFICANT_DIGITS, RoundingMode.HALF_UP);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final Set<String> PREFIXABLE_UNITS = Set.of(
            "m", "s", "m/s", "L/s", "g", "A", "V", "Ω", "W", "J", "N", "N·m",
            "Pa", "Hz", "F", "C", "H", "T", "Wb", "bar");

    private static final Map<Integer, String> SI_PREFIXES = Map.ofEntries(
            Map.entry(-24, "y"),
            Map.entry(-21, "z"),
            Map.entry(-18, "a"),
            Map.entry(-15, "f"),
            Map.entry(-12, "p"),
            Map.entry(-9, "n"),
            Map.entry(-6, "µ"),
            Map.entry(-3, "m"),
            Map.entry(0, ""),
            Map.entry(3, "k"),
            Map.entry(6, "M"),
            Map.entry(9, "G"),
            Map.entry(12, "T"),
            Map.entry(15, "P"),
            Map.entry(18, "E"),
            Map.entry(21, "Z"),
            Map.entry(24, "Y"));

    private EngineeringFormatter() {
    }

    public static String format(BigDecimal value, String unit) {
        String safeUnit = unit == null ? "" : unit;
        if (value.signum() == 0) {
            return appendUnit("0", safeUnit);
        }
        BigDecimal rounded = value.round(DISPLAY);
        int exponent = rounded.precision() - rounded.scale() - 1;
        int engineeringExponent = Math.floorDiv(exponent, 3) * 3;

        if (PREFIXABLE_UNITS.contains(safeUnit) && SI_PREFIXES.containsKey(engineeringExponent)) {
            BigDecimal mantissa = rounded.movePointLeft(engineeringExponent);
            return appendUnit(formatMantissa(mantissa), SI_PREFIXES.get(engineeringExponent) + safeUnit);
        }
        if (engineeringExponent == 0) {
            return appendUnit(formatMantissa(rounded), safeUnit);
        }
        BigDecimal mantissa = rounded.movePointLeft(engineeringExponent);
        String scientific = formatMantissa(mantissa) + "×10" + superscript(engineeringExponent);
        return appendUnit(scientific, safeUnit);
    }

    /**
     * Affichage décimal classique, utile lorsqu'une unité cible est déjà choisie
     * par l'utilisateur (conversion vers km, °C, kWh, etc.).
     */
    public static String formatDecimal(BigDecimal value, String unit) {
        String safeUnit = unit == null ? "" : unit;
        BigDecimal rounded = value.round(DISPLAY);
        if (rounded.signum() == 0) {
            return appendUnit("0", safeUnit);
        }
        BigDecimal absolute = rounded.abs();
        if (absolute.compareTo(new BigDecimal("1E15")) >= 0
                || absolute.compareTo(new BigDecimal("1E-9")) < 0) {
            int exponent = rounded.precision() - rounded.scale() - 1;
            BigDecimal mantissa = rounded.movePointLeft(exponent);
            return appendUnit(formatMantissa(mantissa) + "×10" + superscript(exponent), safeUnit);
        }
        String plain = rounded.stripTrailingZeros().toPlainString();
        boolean negative = plain.startsWith("-");
        if (negative) {
            plain = plain.substring(1);
        }
        int dot = plain.indexOf('.');
        String integerPart = dot >= 0 ? plain.substring(0, dot) : plain;
        String fractionPart = dot >= 0 ? plain.substring(dot + 1) : "";
        String grouped = group(integerPart);
        String text = (negative ? "-" : "") + grouped + (fractionPart.isEmpty() ? "" : "," + fractionPart);
        return appendUnit(text, safeUnit);
    }

    public static BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Valeur requise");
        }
        String normalized = text.replace('\u00A0', ' ')
                .replace('\u202F', ' ')
                .replace('−', '-')
                .replace(',', '.')
                .replaceAll("\\s+", "");
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Valeur requise");
        }
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Valeur numérique invalide");
        }
    }

    private static String formatMantissa(BigDecimal mantissa) {
        BigDecimal stripped = mantissa.round(DISPLAY).stripTrailingZeros();
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0);
        }
        return stripped.toPlainString().replace('.', ',');
    }

    private static String appendUnit(String number, String unit) {
        return unit.isEmpty() ? number : number + " " + unit;
    }

    private static String group(String digits) {
        if (digits.isEmpty()) {
            return "0";
        }
        StringBuilder result = new StringBuilder(digits.length() + digits.length() / 3);
        int firstGroup = digits.length() % 3;
        if (firstGroup == 0) {
            firstGroup = 3;
        }
        result.append(digits, 0, firstGroup);
        for (int i = firstGroup; i < digits.length(); i += 3) {
            result.append(' ').append(digits, i, i + 3);
        }
        return result.toString();
    }

    private static String superscript(int exponent) {
        String digits = Integer.toString(Math.abs(exponent));
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            result.append(switch (digits.charAt(i)) {
                case '0' -> '⁰';
                case '1' -> '¹';
                case '2' -> '²';
                case '3' -> '³';
                case '4' -> '⁴';
                case '5' -> '⁵';
                case '6' -> '⁶';
                case '7' -> '⁷';
                case '8' -> '⁸';
                case '9' -> '⁹';
                default -> '?';
            });
        }
        return (exponent < 0 ? "⁻" : "") + result;
    }
}
