package com.sommeo.core;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyFormatter {

    private MoneyFormatter() {
    }

    public static String format(BigDecimal value, Currency currency) {
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        boolean negative = rounded.signum() < 0;
        String plain = rounded.abs().toPlainString();
        int dot = plain.indexOf('.');
        String integerPart = dot >= 0 ? plain.substring(0, dot) : plain;
        String fractionPart = dot >= 0 ? plain.substring(dot + 1) : "00";
        if (fractionPart.length() < 2) {
            fractionPart = fractionPart + "0".repeat(2 - fractionPart.length());
        }
        String sign = negative ? "-" : "";
        return sign + group(integerPart) + "," + fractionPart + " " + currency.getSymbol();
    }

    public static String formatPlain(BigDecimal value) {
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        return rounded.toPlainString().replace('.', ',');
    }

    public static String formatRate(BigDecimal rate) {
        BigDecimal rounded = rate.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
        if (rounded.scale() < 0) {
            rounded = rounded.setScale(0);
        }
        return rounded.toPlainString().replace('.', ',');
    }

    private static String group(String digits) {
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
}
