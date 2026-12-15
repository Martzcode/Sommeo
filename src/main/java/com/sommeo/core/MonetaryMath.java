package com.sommeo.core;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

public final class MonetaryMath {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal ONE_CENT = new BigDecimal("0.01");

    private MonetaryMath() {
    }

    public record VatBreakdown(BigDecimal exclTax, BigDecimal vat, BigDecimal inclTax) {
    }

    public record MarginResult(
            BigDecimal purchasePrice,
            BigDecimal salePrice,
            BigDecimal marginAmount,
            BigDecimal marginRate,
            BigDecimal markupRate,
            BigDecimal coefficient) {
    }

    public record SplitResult(
            BigDecimal total,
            int parts,
            BigDecimal baseShare,
            BigDecimal higherShare,
            int higherShareCount) {
    }

    public static BigDecimal roundMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static VatBreakdown fromExclTax(BigDecimal exclTax, BigDecimal ratePercent) {
        requireRate(ratePercent);
        BigDecimal excl = roundMoney(exclTax);
        BigDecimal vat = roundMoney(excl.multiply(ratePercent, INTERNAL).divide(HUNDRED, INTERNAL));
        BigDecimal incl = roundMoney(excl.add(vat, INTERNAL));
        return new VatBreakdown(excl, vat, incl);
    }

    public static VatBreakdown fromInclTax(BigDecimal inclTax, BigDecimal ratePercent) {
        requireRate(ratePercent);
        BigDecimal incl = roundMoney(inclTax);
        BigDecimal divisor = BigDecimal.ONE.add(ratePercent.divide(HUNDRED, INTERNAL), INTERNAL);
        BigDecimal excl = roundMoney(incl.divide(divisor, INTERNAL));
        BigDecimal vat = roundMoney(incl.subtract(excl, INTERNAL));
        return new VatBreakdown(excl, vat, incl);
    }

    public static MarginResult analyzeMargin(BigDecimal purchasePrice, BigDecimal salePrice) {
        BigDecimal purchase = roundMoney(purchasePrice);
        BigDecimal sale = roundMoney(salePrice);
        if (purchase.signum() <= 0) {
            throw new IllegalArgumentException("Le prix d'achat doit être supérieur à 0");
        }
        BigDecimal margin = roundMoney(sale.subtract(purchase, INTERNAL));
        BigDecimal marginRate = percent(margin, purchase);
        BigDecimal markupRate = sale.signum() == 0 ? BigDecimal.ZERO.setScale(2) : percent(margin, sale);
        BigDecimal coefficient = sale.divide(purchase, INTERNAL).setScale(4, RoundingMode.HALF_UP);
        return new MarginResult(purchase, sale, margin, marginRate, markupRate, coefficient);
    }

    public static BigDecimal saleFromMarginRate(BigDecimal purchasePrice, BigDecimal marginRatePercent) {
        BigDecimal purchase = roundMoney(purchasePrice);
        if (purchase.signum() <= 0) {
            throw new IllegalArgumentException("Le prix d'achat doit être supérieur à 0");
        }
        BigDecimal multiplier = BigDecimal.ONE.add(marginRatePercent.divide(HUNDRED, INTERNAL), INTERNAL);
        if (multiplier.signum() < 0) {
            throw new IllegalArgumentException("La marge ne peut pas être inférieure à -100 %");
        }
        return roundMoney(purchase.multiply(multiplier, INTERNAL));
    }

    public static BigDecimal saleFromCoefficient(BigDecimal purchasePrice, BigDecimal coefficient) {
        BigDecimal purchase = roundMoney(purchasePrice);
        if (purchase.signum() <= 0) {
            throw new IllegalArgumentException("Le prix d'achat doit être supérieur à 0");
        }
        if (coefficient.signum() <= 0) {
            throw new IllegalArgumentException("Le coefficient doit être supérieur à 0");
        }
        return roundMoney(purchase.multiply(coefficient, INTERNAL));
    }

    public static SplitResult split(BigDecimal amount, int parts) {
        if (parts <= 0) {
            throw new IllegalArgumentException("Le nombre de parts doit être supérieur à 0");
        }
        BigDecimal total = roundMoney(amount);
        if (total.signum() < 0) {
            throw new IllegalArgumentException("Le montant à partager doit être positif");
        }
        BigInteger cents = total.movePointRight(2).toBigIntegerExact();
        BigInteger[] quotientAndRemainder = cents.divideAndRemainder(BigInteger.valueOf(parts));
        int higherCount = quotientAndRemainder[1].intValue();
        BigDecimal baseShare = new BigDecimal(quotientAndRemainder[0]).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal higherShare = higherCount == 0 ? baseShare : baseShare.add(ONE_CENT);
        return new SplitResult(total, parts, baseShare, higherShare, higherCount);
    }

    private static BigDecimal percent(BigDecimal value, BigDecimal base) {
        return value.multiply(HUNDRED, INTERNAL).divide(base, INTERNAL).setScale(2, RoundingMode.HALF_UP);
    }

    private static void requireRate(BigDecimal ratePercent) {
        if (ratePercent.signum() < 0) {
            throw new IllegalArgumentException("Le taux ne peut pas être négatif");
        }
    }
}
