package com.sommeo.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MonetaryMathTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void computesVatFromExclTax() {
        MonetaryMath.VatBreakdown vat = MonetaryMath.fromExclTax(bd("100"), bd("20"));
        assertEquals(bd("100.00"), vat.exclTax());
        assertEquals(bd("20.00"), vat.vat());
        assertEquals(bd("120.00"), vat.inclTax());

        MonetaryMath.VatBreakdown reduced = MonetaryMath.fromExclTax(bd("49.99"), bd("5.5"));
        assertEquals(bd("49.99"), reduced.exclTax());
        assertEquals(bd("2.75"), reduced.vat());
        assertEquals(bd("52.74"), reduced.inclTax());
    }

    @Test
    void extractsHtAndVatFromInclTax() {
        MonetaryMath.VatBreakdown vat = MonetaryMath.fromInclTax(bd("120"), bd("20"));
        assertEquals(bd("100.00"), vat.exclTax());
        assertEquals(bd("20.00"), vat.vat());
        assertEquals(bd("120.00"), vat.inclTax());

        MonetaryMath.VatBreakdown other = MonetaryMath.fromInclTax(bd("52.74"), bd("5.5"));
        assertEquals(bd("49.99"), other.exclTax());
        assertEquals(bd("2.75"), other.vat());
    }

    @Test
    void rejectsInvalidVatRate() {
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.fromExclTax(bd("100"), bd("-1")));
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.fromInclTax(bd("100"), bd("-1")));
    }

    @Test
    void analyzesMarginAndMarkup() {
        MonetaryMath.MarginResult result = MonetaryMath.analyzeMargin(bd("100"), bd("150"));
        assertEquals(bd("50.00"), result.marginAmount());
        assertEquals(bd("50.00"), result.marginRate());
        assertEquals(bd("33.33"), result.markupRate());
        assertEquals(bd("1.5000"), result.coefficient());
    }

    @Test
    void computesSalePriceFromMarginOrCoefficient() {
        assertEquals(bd("150.00"), MonetaryMath.saleFromMarginRate(bd("100"), bd("50")));
        assertEquals(bd("180.00"), MonetaryMath.saleFromCoefficient(bd("100"), bd("1.8")));
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.saleFromMarginRate(bd("0"), bd("20")));
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.saleFromMarginRate(bd("100"), bd("-150")));
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.saleFromCoefficient(bd("100"), bd("0")));
    }

    @Test
    void splitsAmountAndDistributesRemainderCents() {
        MonetaryMath.SplitResult exact = MonetaryMath.split(bd("100"), 4);
        assertEquals(bd("25.00"), exact.baseShare());
        assertEquals(0, exact.higherShareCount());
        assertEquals(bd("25.00"), exact.higherShare());

        MonetaryMath.SplitResult uneven = MonetaryMath.split(bd("100"), 3);
        assertEquals(bd("33.33"), uneven.baseShare());
        assertEquals(bd("33.34"), uneven.higherShare());
        assertEquals(1, uneven.higherShareCount());

        MonetaryMath.SplitResult cents = MonetaryMath.split(bd("0.05"), 2);
        assertEquals(bd("0.02"), cents.baseShare());
        assertEquals(bd("0.03"), cents.higherShare());
        assertEquals(1, cents.higherShareCount());

        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.split(bd("10"), 0));
        assertThrows(IllegalArgumentException.class, () -> MonetaryMath.split(bd("-10"), 2));
    }
}
