package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Moteur monétaire à évaluation immédiate, avec des montants arrondis au centime.
 */
public final class MonetaryCalculatorEngine {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final int MAX_INPUT_DIGITS = 12;
    private static final String ERROR_TEXT = "Erreur";

    private Currency currency = Currency.EUR;
    private String currentInput = "0";
    private BigDecimal accumulator = BigDecimal.ZERO;
    private Character pendingOperator;
    private Character lastOperator;
    private BigDecimal lastOperand;
    private boolean replaceInput;
    private boolean error;
    private String customExpression = "";

    public String getDisplay() {
        return error ? ERROR_TEXT : MoneyFormatter.format(parseCurrent(), currency);
    }

    public String getExpression() {
        if (error) {
            return "";
        }
        if (!customExpression.isEmpty()) {
            return customExpression;
        }
        if (pendingOperator == null) {
            return "";
        }
        return MoneyFormatter.format(accumulator, currency) + " " + operatorSymbol(pendingOperator);
    }

    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency) {
        if (currency != null) {
            this.currency = currency;
        }
    }

    public BigDecimal getValue() {
        return error ? BigDecimal.ZERO : parseCurrent();
    }

    public String getEditableAmount() {
        return MoneyFormatter.formatPlain(getValue());
    }

    public void setValue(BigDecimal value, String expression) {
        BigDecimal rounded = MonetaryMath.roundMoney(value);
        error = false;
        accumulator = rounded;
        pendingOperator = null;
        lastOperator = null;
        lastOperand = null;
        currentInput = rounded.toPlainString();
        replaceInput = true;
        customExpression = expression == null ? "" : expression;
    }

    public void inputDigit(char digit) {
        if (digit < '0' || digit > '9') {
            return;
        }
        if (error) {
            clear();
        }
        customExpression = "";
        if (replaceInput) {
            currentInput = String.valueOf(digit);
            replaceInput = false;
            lastOperator = null;
            return;
        }
        int fractionLength = fractionLength();
        if (fractionLength >= 2) {
            return;
        }
        if (currentInput.equals("0")) {
            currentInput = String.valueOf(digit);
        } else if (currentInput.equals("-0")) {
            currentInput = "-" + digit;
        } else if (countDigits(currentInput) < MAX_INPUT_DIGITS) {
            currentInput += digit;
        }
    }

    public void inputDoubleZero() {
        if (error) {
            clear();
        }
        if (replaceInput) {
            currentInput = "0";
            replaceInput = false;
            lastOperator = null;
        }
        inputDigit('0');
        inputDigit('0');
    }

    public void inputDecimal() {
        if (error) {
            clear();
        }
        customExpression = "";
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
        customExpression = "";
        lastOperator = null;
        if (pendingOperator != null && !replaceInput) {
            BigDecimal result = compute(accumulator, parseCurrent(), pendingOperator);
            if (result == null) {
                return;
            }
            accumulator = result;
            currentInput = result.toPlainString();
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
        customExpression = "";
        if (pendingOperator != null) {
            BigDecimal right = parseCurrent();
            Character operator = pendingOperator;
            BigDecimal result = compute(accumulator, right, operator);
            if (result == null) {
                return;
            }
            lastOperator = operator;
            lastOperand = right;
            pendingOperator = null;
            accumulator = result;
            currentInput = result.toPlainString();
            replaceInput = true;
        } else if (lastOperator != null) {
            BigDecimal result = compute(parseCurrent(), lastOperand, lastOperator);
            if (result == null) {
                return;
            }
            accumulator = result;
            currentInput = result.toPlainString();
            replaceInput = true;
        }
    }

    public void percent() {
        if (error) {
            return;
        }
        customExpression = "";
        BigDecimal value = parseCurrent();
        if (pendingOperator != null && (pendingOperator == '+' || pendingOperator == '-')) {
            value = MonetaryMath.roundMoney(accumulator.multiply(value, INTERNAL).divide(BigDecimal.valueOf(100), INTERNAL));
        } else {
            value = MonetaryMath.roundMoney(value.divide(BigDecimal.valueOf(100), INTERNAL));
            if (pendingOperator == null) {
                lastOperator = null;
            }
        }
        currentInput = value.toPlainString();
        replaceInput = true;
    }

    public void toggleSign() {
        if (error) {
            return;
        }
        customExpression = "";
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
        customExpression = "";
        if (replaceInput) {
            return;
        }
        lastOperator = null;
        if (currentInput.length() <= 1 || (currentInput.length() == 2 && currentInput.startsWith("-"))) {
            currentInput = "0";
            return;
        }
        currentInput = currentInput.substring(0, currentInput.length() - 1);
        if (currentInput.equals("-") || currentInput.isEmpty()) {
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
        customExpression = "";
    }

    private BigDecimal compute(BigDecimal left, BigDecimal right, char operator) {
        BigDecimal result;
        switch (operator) {
            case '+':
                result = left.add(right, INTERNAL);
                break;
            case '-':
                result = left.subtract(right, INTERNAL);
                break;
            case '*':
                result = left.multiply(right, INTERNAL);
                break;
            case '/':
                if (right.signum() == 0) {
                    enterError();
                    return null;
                }
                result = left.divide(right, INTERNAL);
                break;
            default:
                return null;
        }
        return MonetaryMath.roundMoney(result);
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

    private int fractionLength() {
        int dot = currentInput.indexOf('.');
        return dot < 0 ? 0 : currentInput.length() - dot - 1;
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
}
