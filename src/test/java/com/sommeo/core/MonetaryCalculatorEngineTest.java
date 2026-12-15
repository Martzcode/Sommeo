package com.sommeo.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonetaryCalculatorEngineTest {

    private MonetaryCalculatorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new MonetaryCalculatorEngine();
    }

    private void type(String text) {
        for (char c : text.toCharArray()) {
            if (c >= '0' && c <= '9') {
                engine.inputDigit(c);
            } else if (c == '.') {
                engine.inputDecimal();
            } else if (c == '+' || c == '-' || c == '*' || c == '/') {
                engine.inputOperator(c);
            } else if (c == '=') {
                engine.equals();
            } else if (c == '%') {
                engine.percent();
            }
        }
    }

    @Test
    void formatsAmountsInFrenchWithCurrency() {
        type("1234.56");
        assertEquals("1 234,56 €", engine.getDisplay());
        engine.setCurrency(Currency.USD);
        assertEquals("1 234,56 $", engine.getDisplay());
        engine.clear();
        assertEquals("0,00 $", engine.getDisplay());
    }

    @Test
    void computesWithExactDecimalsAndRoundsToCents() {
        type("0.1+0.2=");
        assertEquals("0,30 €", engine.getDisplay());

        engine.clear();
        type("10/3=");
        assertEquals("3,33 €", engine.getDisplay());
        type("*3=");
        assertEquals("9,99 €", engine.getDisplay());
    }

    @Test
    void supportsDoubleZeroAndLimitsDecimalsToTwoPlaces() {
        type("12.");
        engine.inputDoubleZero();
        assertEquals("12,00 €", engine.getDisplay());

        engine.clear();
        type("12.345");
        assertEquals("12,34 €", engine.getDisplay());
    }

    @Test
    void handlesPercentagesLikeABusinessCalculator() {
        type("100+20%=");
        assertEquals("120,00 €", engine.getDisplay());

        engine.clear();
        type("100-20%=");
        assertEquals("80,00 €", engine.getDisplay());

        engine.clear();
        type("200*15%=");
        assertEquals("30,00 €", engine.getDisplay());

        engine.clear();
        type("50%");
        assertEquals("0,50 €", engine.getDisplay());
    }

    @Test
    void repeatsLastOperationAndSupportsSignBackspaceClear() {
        type("2+3=");
        assertEquals("5,00 €", engine.getDisplay());
        engine.equals();
        assertEquals("8,00 €", engine.getDisplay());

        engine.clear();
        type("12.56");
        engine.backspace();
        assertEquals("12,50 €", engine.getDisplay());
        engine.toggleSign();
        assertEquals("-12,50 €", engine.getDisplay());
        engine.clear();
        assertEquals("0,00 €", engine.getDisplay());
        assertEquals("", engine.getExpression());
    }

    @Test
    void showsDivisionByZeroThenRecoversOnDigit() {
        type("10/0=");
        assertEquals("Erreur", engine.getDisplay());
        engine.inputDigit('7');
        assertEquals("7,00 €", engine.getDisplay());
    }

    @Test
    void acceptsExternalResultsAndExpression() {
        engine.setValue(new BigDecimal("123.456"), "TVA");
        assertEquals("123,46 €", engine.getDisplay());
        assertEquals("TVA", engine.getExpression());
        assertEquals("123,46", engine.getEditableAmount());
        type("+10=");
        assertEquals("133,46 €", engine.getDisplay());
    }

    @Test
    void handlesLargeAmountsAndCurrencyChange() {
        type("999999999.99");
        assertEquals("999 999 999,99 €", engine.getDisplay());
        type("*1000=");
        assertTrue(engine.getDisplay().endsWith(" €"));
        assertTrue(engine.getDisplay().contains("999 999"));
    }
}
