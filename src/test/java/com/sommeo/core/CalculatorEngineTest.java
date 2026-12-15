package com.sommeo.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculatorEngineTest {

    private CalculatorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new CalculatorEngine();
    }

    private void type(String sequence) {
        for (char c : sequence.toCharArray()) {
            if (c >= '0' && c <= '9') {
                engine.inputDigit(c);
            } else if (c == '.') {
                engine.inputDecimal();
            } else if (c == '=') {
                engine.equals();
            } else if (c == '%') {
                engine.percent();
            } else if (c == '+' || c == '-' || c == '*' || c == '/') {
                engine.inputOperator(c);
            }
        }
    }

    @Test
    void startsAtZero() {
        assertEquals("0", engine.getDisplay());
        assertEquals("", engine.getExpression());
    }

    @Test
    void addsTwoNumbers() {
        type("12+8=");
        assertEquals("20", engine.getDisplay());
    }

    @Test
    void usesImmediateEvaluationOrder() {
        type("2+3*4=");
        assertEquals("20", engine.getDisplay());
    }

    @Test
    void handlesDecimalPrecision() {
        type("0.1+0.2=");
        assertEquals("0.3", engine.getDisplay());
    }

    @Test
    void showsExpressionWhileComputing() {
        type("15+");
        assertEquals("15 +", engine.getExpression());
    }

    @Test
    void replacesOperatorWhenPressedTwice() {
        type("5+-3=");
        assertEquals("2", engine.getDisplay());
    }

    @Test
    void repeatsLastOperationOnEquals() {
        type("2+3=");
        assertEquals("5", engine.getDisplay());
        engine.equals();
        assertEquals("8", engine.getDisplay());
    }

    @Test
    void computesPercentForAddition() {
        type("200+10%=");
        assertEquals("220", engine.getDisplay());
    }

    @Test
    void computesPercentForMultiplication() {
        type("200*10%=");
        assertEquals("20", engine.getDisplay());
    }

    @Test
    void handlesDivisionByZeroAndRecovers() {
        type("8/0=");
        assertEquals("Erreur", engine.getDisplay());
        engine.inputDigit('4');
        assertEquals("4", engine.getDisplay());
    }

    @Test
    void togglesSign() {
        type("42");
        engine.toggleSign();
        assertEquals("-42", engine.getDisplay());
        engine.toggleSign();
        assertEquals("42", engine.getDisplay());
    }

    @Test
    void backspaceRemovesLastCharacter() {
        type("123");
        engine.backspace();
        assertEquals("12", engine.getDisplay());
        engine.backspace();
        engine.backspace();
        assertEquals("0", engine.getDisplay());
    }

    @Test
    void clearResetsEverything() {
        type("9+3");
        engine.clear();
        assertEquals("0", engine.getDisplay());
        assertEquals("", engine.getExpression());
    }

    @Test
    void formatsTrailingZeros() {
        type("10/4=");
        assertEquals("2.5", engine.getDisplay());
        engine.clear();
        type("1/3=");
        assertEquals("0.333333333333333", engine.getDisplay());
    }
}
