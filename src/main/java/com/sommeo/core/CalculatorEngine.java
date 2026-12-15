package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Moteur de calcul à évaluation immédiate (2 + 3 × 4 = 20),
 * avec une précision interne élevée via {@link BigDecimal}.
 */
public final class CalculatorEngine {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final MathContext DISPLAY = new MathContext(15, RoundingMode.HALF_UP);
    private static final int MAX_INPUT_DIGITS = 16;
    private static final String ERROR_TEXT = "Erreur";

    private String currentInput = "0";
    private BigDecimal accumulator = BigDecimal.ZERO;
    private Character pendingOperator;
    private Character lastOperator;
    private BigDecimal lastOperand;
    private boolean replaceInput;
    private boolean error;

    public String getDisplay() {
        return error ? ERROR_TEXT : currentInput;
    }

    public String getExpression() {
        if (error || pendingOperator == null) {
            return "";
        }
        return format(accumulator) + " " + operatorSymbol(pendingOperator);
    }

    public void inputDigit(char digit) {
        if (digit < '0' || digit > '9') {
            return;
        }
        if (error) {
            clear();
        }
        if (replaceInput) {
            currentInput = String.valueOf(digit);
            replaceInput = false;
            lastOperator = null;
        } else if (currentInput.equals("0")) {
            currentInput = String.valueOf(digit);
        } else if (currentInput.equals("-0")) {
            currentInput = "-" + digit;
        } else if (countDigits(currentInput) < MAX_INPUT_DIGITS) {
            currentInput += digit;
        }
    }

    public void inputDecimal() {
        if (error) {
            clear();
        }
        if (replaceInput) {
            currentInput = "0.";
            replaceInput = false;
            lastOperator = null;
        } else if (!currentInput.contains(".")) {
            currentInput += ".";
        }
    }

    public void inputOperator(char operator) {
        if (error || !isOperator(operator)) {
            return;
        }
        lastOperator = null;
        if (pendingOperator != null && !replaceInput) {
            BigDecimal result = compute(accumulator, parseCurrent(), pendingOperator);
            if (result == null) {
                return;
            }
            accumulator = result;
            currentInput = format(result);
        } else {
            accumulator = parseCurrent();
        }
        pendingOperator = operator;
        replaceInput = true;
    }

    public void equals() {
        if (error) {
            return;
        }
        if (pendingOperator != null) {
            BigDecimal right = parseCurrent();
            BigDecimal result = compute(accumulator, right, pendingOperator);
            if (result == null) {
                return;
            }
            lastOperator = pendingOperator;
            lastOperand = right;
            pendingOperator = null;
            accumulator = result;
            currentInput = format(result);
            replaceInput = true;
        } else if (lastOperator != null) {
            BigDecimal result = compute(parseCurrent(), lastOperand, lastOperator);
            if (result == null) {
                return;
            }
            accumulator = result;
            currentInput = format(result);
            replaceInput = true;
        }
    }

    public void percent() {
        if (error) {
            return;
        }
        BigDecimal value = parseCurrent();
        if (pendingOperator != null && (pendingOperator == '+' || pendingOperator == '-')) {
            value = accumulator.multiply(value, INTERNAL).divide(BigDecimal.valueOf(100), INTERNAL);
        } else {
            value = value.divide(BigDecimal.valueOf(100), INTERNAL);
            if (pendingOperator == null) {
                lastOperator = null;
            }
        }
        currentInput = format(value);
        replaceInput = true;
    }

    public void toggleSign() {
        if (error) {
            return;
        }
        if (currentInput.startsWith("-")) {
            currentInput = currentInput.substring(1);
        } else if (!currentInput.equals("0")) {
            currentInput = "-" + currentInput;
        }
        lastOperator = null;
    }

    public void backspace() {
        if (error) {
            clear();
            return;
        }
        if (replaceInput) {
            return;
        }
        lastOperator = null;
        if (currentInput.length() <= 1
                || (currentInput.length() == 2 && currentInput.startsWith("-"))) {
            currentInput = "0";
            return;
        }
        currentInput = currentInput.substring(0, currentInput.length() - 1);
        if (currentInput.equals("-")) {
            currentInput = "0";
        }
    }

    public void clear() {
        currentInput = "0";
        accumulator = BigDecimal.ZERO;
        pendingOperator = null;
        lastOperator = null;
        lastOperand = null;
        replaceInput = false;
        error = false;
    }

    private BigDecimal compute(BigDecimal left, BigDecimal right, char operator) {
        switch (operator) {
            case '+':
                return left.add(right, INTERNAL);
            case '-':
                return left.subtract(right, INTERNAL);
            case '*':
                return left.multiply(right, INTERNAL);
            case '/':
                if (right.signum() == 0) {
                    enterError();
                    return null;
                }
                return left.divide(right, INTERNAL);
            default:
                return null;
        }
    }

    private void enterError() {
        error = true;
        currentInput = ERROR_TEXT;
        pendingOperator = null;
        lastOperator = null;
        lastOperand = null;
        replaceInput = true;
    }

    private BigDecimal parseCurrent() {
        if (error) {
            return BigDecimal.ZERO;
        }
        String value = currentInput.endsWith(".") ? currentInput.substring(0, currentInput.length() - 1) : currentInput;
        if (value.isEmpty() || value.equals("-")) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value);
    }

    private static boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/';
    }

    private static int countDigits(String value) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private static String operatorSymbol(char operator) {
        switch (operator) {
            case '*':
                return "×";
            case '/':
                return "÷";
            case '-':
                return "−";
            default:
                return String.valueOf(operator);
        }
    }

    public static String format(BigDecimal value) {
        if (value.signum() == 0) {
            return "0";
        }
        BigDecimal rounded = value.round(DISPLAY).stripTrailingZeros();
        if (rounded.scale() < 0) {
            rounded = rounded.setScale(0);
        }
        String text = rounded.toPlainString();
        return text.equals("-0") ? "0" : text;
    }
}
