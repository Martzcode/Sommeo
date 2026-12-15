package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Moteur du mode scientifique : évalue une expression complète avec priorités,
 * parenthèses, fonctions, constantes et opérateurs postfixes.
 */
public final class ScientificCalculatorEngine {

    public enum AngleMode {
        DEG, RAD, GRAD
    }

    private static final MathContext DISPLAY = new MathContext(12, RoundingMode.HALF_UP);
    private static final String ERROR_TEXT = "Erreur";
    private static final String MINUS = "−";
    private static final String MULTIPLY = "×";
    private static final String DIVIDE = "÷";
    private static final int MAX_EXPRESSION_LENGTH = 80;

    private static final List<String> FUNCTION_TOKENS = sortedFunctionTokens(
            "sin(", "cos(", "tan(", "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
            "sinh(", "cosh(", "tanh(", "sinh⁻¹(", "cosh⁻¹(", "tanh⁻¹(",
            "ln(", "log(", "√(", "∛(", "eˣ(", "10ˣ(",
            "floor(", "ceil(", "round(", "abs(");

    private final StringBuilder expression = new StringBuilder();
    private AngleMode angleMode = AngleMode.DEG;
    private boolean justEvaluated;
    private boolean error;
    private String lastEvaluatedExpression = "";
    private double memory;
    private boolean memoryStored;
    private double lastAnswer;
    private boolean hasAnswer;

    private static List<String> sortedFunctionTokens(String... tokens) {
        List<String> list = new ArrayList<>(Arrays.asList(tokens));
        list.sort(Comparator.comparingInt(String::length).reversed());
        return List.copyOf(list);
    }

    public String getDisplay() {
        if (error) {
            return ERROR_TEXT;
        }
        return expression.length() == 0 ? "0" : expression.toString();
    }

    public String getSecondaryDisplay() {
        if (error) {
            return lastEvaluatedExpression.isEmpty() ? "" : lastEvaluatedExpression + " =";
        }
        if (justEvaluated) {
            return lastEvaluatedExpression.isEmpty() ? "" : lastEvaluatedExpression + " =";
        }
        if (expression.length() == 0) {
            return "";
        }
        try {
            String source = autoClosed(expression.toString());
            double value = new Parser(source).parse();
            String result = format(value);
            if (result.equals(expression.toString())) {
                return "";
            }
            return "= " + result;
        } catch (EvaluationException exception) {
            return "";
        }
    }

    public AngleMode getAngleMode() {
        return angleMode;
    }

    public void toggleAngleMode() {
        switch (angleMode) {
            case DEG:
                angleMode = AngleMode.RAD;
                break;
            case RAD:
                angleMode = AngleMode.GRAD;
                break;
            case GRAD:
                angleMode = AngleMode.DEG;
                break;
            default:
                angleMode = AngleMode.DEG;
        }
    }

    public boolean hasMemory() {
        return memoryStored;
    }

    public boolean hasAnswer() {
        return hasAnswer;
    }

    public void memoryClear() {
        memory = 0;
        memoryStored = false;
    }

    public void memoryRecall() {
        if (memoryStored) {
            insertValue(memory);
        }
    }

    public void memoryAdd() {
        Double value = evaluateCurrentSilently();
        if (value != null) {
            memory += value;
            memoryStored = true;
        }
    }

    public void memorySubtract() {
        Double value = evaluateCurrentSilently();
        if (value != null) {
            memory -= value;
            memoryStored = true;
        }
    }

    public void inputAnswer() {
        if (hasAnswer) {
            insertValue(lastAnswer);
        }
    }

    public void inputExponent() {
        resetAfterError();
        if (justEvaluated) {
            startNewExpression();
        }
        if (expression.length() == 0 || expression.length() >= MAX_EXPRESSION_LENGTH) {
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (!Character.isDigit(last) && last != '.') {
            return;
        }
        if (currentNumberHasExponent()) {
            return;
        }
        expression.append('E');
    }

    public void inputDigit(char digit) {
        if (digit < '0' || digit > '9') {
            return;
        }
        resetAfterError();
        if (expression.length() >= MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (justEvaluated) {
            startNewExpression();
        }
        if (expression.length() == 0) {
            expression.append(digit);
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (Character.isDigit(last)) {
            if (last == '0' && isSingleZero()) {
                expression.setCharAt(expression.length() - 1, digit);
            } else {
                expression.append(digit);
            }
        } else if (last == '.') {
            expression.append(digit);
        } else if (last == ')' || last == 'π' || last == 'e' || isPostfix(last)) {
            expression.append(MULTIPLY).append(digit);
        } else {
            expression.append(digit);
        }
    }

    public void inputDecimal() {
        resetAfterError();
        if (justEvaluated) {
            startNewExpression();
        }
        if (expression.length() >= MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (expression.length() == 0) {
            expression.append("0.");
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (Character.isDigit(last) || last == '.') {
            if (!currentNumberContainsDecimal()) {
                expression.append('.');
            }
        } else if (last == '(' || isBinaryOperator(last) || last == MINUS.charAt(0)) {
            expression.append("0.");
        } else if (endsOperand(last) || isPostfix(last)) {
            expression.append(MULTIPLY).append("0.");
        }
    }

    public void inputOperator(char operator) {
        char pretty = prettyOperator(operator);
        if (pretty == 0) {
            return;
        }
        resetAfterError();
        if (justEvaluated) {
            justEvaluated = false;
        }
        if (expression.length() == 0) {
            if (pretty == '−') {
                expression.append(pretty);
            }
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (last == 'E') {
            if (pretty == '−' || pretty == '+') {
                expression.append(pretty);
            }
            return;
        }
        if (expression.length() == 1 && last == '−') {
            return;
        }
        if (isBinaryOperator(last)) {
            expression.setCharAt(expression.length() - 1, pretty);
        } else if (last == '(') {
            if (pretty == '−') {
                expression.append(pretty);
            }
        } else if (endsOperand(last) || isPostfix(last)) {
            expression.append(pretty);
        }
    }

    public void inputFunction(String token) {
        if (!FUNCTION_TOKENS.contains(token)) {
            return;
        }
        resetAfterError();
        if (expression.length() + token.length() > MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (justEvaluated) {
            String result = expression.toString();
            expression.setLength(0);
            expression.append(token).append(result).append(')');
            justEvaluated = false;
            return;
        }
        if (expression.length() > 0) {
            char last = expression.charAt(expression.length() - 1);
            if (endsOperand(last) || isPostfix(last)) {
                expression.append(MULTIPLY);
            }
        }
        expression.append(token);
    }

    public void inputConstant(char constant) {
        if (constant != 'π' && constant != 'e') {
            return;
        }
        resetAfterError();
        if (justEvaluated) {
            startNewExpression();
        }
        if (expression.length() >= MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (expression.length() > 0) {
            char last = expression.charAt(expression.length() - 1);
            if (last == ')' || isPostfix(last)) {
                expression.append(MULTIPLY);
            }
        }
        expression.append(constant);
    }

    public void inputOpenParen() {
        resetAfterError();
        if (justEvaluated) {
            startNewExpression();
        }
        if (expression.length() >= MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (expression.length() > 0) {
            char last = expression.charAt(expression.length() - 1);
            if (endsOperand(last) || isPostfix(last)) {
                expression.append(MULTIPLY);
            }
        }
        expression.append('(');
    }

    public void inputCloseParen() {
        resetAfterError();
        if (justEvaluated || expression.length() == 0) {
            return;
        }
        if (countChar('(', expression) <= countChar(')', expression)) {
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (endsOperand(last) || isPostfix(last)) {
            expression.append(')');
        }
    }

    public void toggleSign() {
        resetAfterError();
        if (justEvaluated) {
            justEvaluated = false;
            if (expression.length() > 0 && (expression.charAt(0) == '-' || expression.charAt(0) == '−')) {
                expression.deleteCharAt(0);
            } else {
                expression.insert(0, MINUS);
            }
            return;
        }
        if (expression.length() == 0) {
            expression.append(MINUS);
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (last == '(' || isBinaryOperator(last)) {
            if (expression.length() >= 2) {
                char before = expression.charAt(expression.length() - 2);
                if (last == '−' && (before == '(' || isBinaryOperator(before))) {
                    expression.deleteCharAt(expression.length() - 1);
                    return;
                }
            } else if (last == '−') {
                expression.setLength(0);
                return;
            }
            expression.append(MINUS);
            return;
        }
        int start = findTrailingOperandStart();
        if (start < 0) {
            return;
        }
        if (expression.charAt(start) == '−') {
            expression.deleteCharAt(start);
        } else {
            expression.insert(start, MINUS);
        }
    }

    public void applyPostfix(char postfix) {
        if (postfix != '!' && postfix != '%') {
            return;
        }
        resetAfterError();
        if (justEvaluated) {
            justEvaluated = false;
        }
        if (expression.length() == 0 || findTrailingOperandStart() < 0) {
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (last == postfix) {
            return;
        }
        if (expression.length() < MAX_EXPRESSION_LENGTH) {
            expression.append(postfix);
        }
    }

    public void reciprocal() {
        resetAfterError();
        if (justEvaluated) {
            String result = expression.toString();
            justEvaluated = false;
            expression.setLength(0);
            expression.append("1").append(DIVIDE).append('(').append(result).append(')');
            return;
        }
        if (expression.length() == 0) {
            return;
        }
        int start = findTrailingOperandStart();
        if (start < 0) {
            return;
        }
        String operand = expression.substring(start);
        expression.replace(start, expression.length(), "1" + DIVIDE + "(" + operand + ")");
    }

    public void square() {
        raiseToPower(2);
    }

    public void cube() {
        raiseToPower(3);
    }

    private void raiseToPower(int exponent) {
        resetAfterError();
        if (expression.length() == 0) {
            return;
        }
        String suffix = "^" + exponent;
        if (justEvaluated) {
            justEvaluated = false;
            if (expression.length() + suffix.length() <= MAX_EXPRESSION_LENGTH) {
                expression.append(suffix);
            }
            return;
        }
        if (findTrailingOperandStart() >= 0 && expression.length() + suffix.length() <= MAX_EXPRESSION_LENGTH) {
            expression.append(suffix);
        }
    }

    public void backspace() {
        if (error) {
            error = false;
            lastEvaluatedExpression = "";
            return;
        }
        if (expression.length() == 0) {
            justEvaluated = false;
            return;
        }
        justEvaluated = false;
        for (String token : FUNCTION_TOKENS) {
            if (expressionEndsWith(token)) {
                expression.setLength(expression.length() - token.length());
                return;
            }
        }
        expression.setLength(expression.length() - 1);
    }

    public void clear() {
        expression.setLength(0);
        justEvaluated = false;
        error = false;
        lastEvaluatedExpression = "";
    }

    public void equals() {
        if (error || expression.length() == 0 || justEvaluated) {
            return;
        }
        String source = null;
        try {
            source = autoClosed(expression.toString());
            double value = new Parser(source).parse();
            String result = format(value);
            lastEvaluatedExpression = source;
            expression.setLength(0);
            expression.append(result);
            justEvaluated = true;
            lastAnswer = value;
            hasAnswer = true;
        } catch (EvaluationException exception) {
            error = true;
            lastEvaluatedExpression = source == null ? expression.toString() : source;
            justEvaluated = false;
        }
    }

    private void resetAfterError() {
        if (error) {
            clear();
        }
    }

    private void startNewExpression() {
        expression.setLength(0);
        justEvaluated = false;
        lastEvaluatedExpression = "";
    }

    private boolean expressionEndsWith(String suffix) {
        int offset = expression.length() - suffix.length();
        return offset >= 0 && expression.indexOf(suffix, offset) == offset;
    }

    private boolean currentNumberContainsDecimal() {
        for (int i = expression.length() - 1; i >= 0; i--) {
            char c = expression.charAt(i);
            if (Character.isDigit(c)) {
                continue;
            }
            if (c == '.') {
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean currentNumberHasExponent() {
        for (int i = expression.length() - 1; i >= 0; i--) {
            char c = expression.charAt(i);
            if (c == 'E' || c == 'e') {
                return true;
            }
            if (Character.isDigit(c) || c == '.') {
                continue;
            }
            return false;
        }
        return false;
    }

    private Double evaluateCurrentSilently() {
        if (error) {
            return null;
        }
        String raw = expression.length() == 0 ? "0" : expression.toString();
        try {
            String source = autoClosed(raw);
            return new Parser(source).parse();
        } catch (EvaluationException exception) {
            return null;
        }
    }

    private void insertValue(double value) {
        resetAfterError();
        if (expression.length() > 0) {
            char last = expression.charAt(expression.length() - 1);
            if (last == 'E') {
                return;
            }
        }
        String text;
        try {
            text = format(value);
        } catch (EvaluationException exception) {
            return;
        }
        if (justEvaluated) {
            startNewExpression();
        }
        String prettyText = text.startsWith("-") ? MINUS + text.substring(1) : text;
        int needed = prettyText.length() + 3;
        if (expression.length() + needed > MAX_EXPRESSION_LENGTH) {
            return;
        }
        if (expression.length() == 0) {
            expression.append(prettyText);
            return;
        }
        char last = expression.charAt(expression.length() - 1);
        if (endsOperand(last) || isPostfix(last)) {
            expression.append(MULTIPLY);
            if (value < 0) {
                expression.append('(').append(prettyText).append(')');
            } else {
                expression.append(prettyText);
            }
        } else {
            expression.append(prettyText);
        }
    }

    private boolean isSingleZero() {
        int length = expression.length();
        if (length == 0 || expression.charAt(length - 1) != '0') {
            return false;
        }
        if (length == 1) {
            return true;
        }
        char before = expression.charAt(length - 2);
        return before == '(' || isBinaryOperator(before) || before == '−';
    }

    private int findTrailingOperandStart() {
        if (expression.length() == 0) {
            return -1;
        }
        int i = expression.length() - 1;
        while (i >= 0 && (expression.charAt(i) == '!' || expression.charAt(i) == '%')) {
            i--;
        }
        if (i < 0) {
            return -1;
        }
        char c = expression.charAt(i);
        int start;
        if (Character.isDigit(c) || c == '.') {
            start = i;
            while (start > 0 && (Character.isDigit(expression.charAt(start - 1)) || expression.charAt(start - 1) == '.')) {
                start--;
            }
            if (start >= 2
                    && (expression.charAt(start - 1) == '+' || expression.charAt(start - 1) == '-' || expression.charAt(start - 1) == '−')
                    && (expression.charAt(start - 2) == 'E' || expression.charAt(start - 2) == 'e')) {
                start -= 2;
                while (start > 0 && (Character.isDigit(expression.charAt(start - 1)) || expression.charAt(start - 1) == '.')) {
                    start--;
                }
            }
        } else if (c == 'π' || c == 'e') {
            start = i;
        } else if (c == ')') {
            int depth = 0;
            int open = -1;
            for (int j = i; j >= 0; j--) {
                char current = expression.charAt(j);
                if (current == ')') {
                    depth++;
                } else if (current == '(') {
                    depth--;
                    if (depth == 0) {
                        open = j;
                        break;
                    }
                }
            }
            if (open < 0) {
                return -1;
            }
            start = open;
            for (String token : FUNCTION_TOKENS) {
                int tokenStart = open - (token.length() - 1);
                if (tokenStart >= 0 && expression.indexOf(token, tokenStart) == tokenStart) {
                    start = tokenStart;
                    break;
                }
            }
        } else {
            return -1;
        }
        if (start > 0 && expression.charAt(start - 1) == '−') {
            int beforeMinus = start - 2;
            if (beforeMinus < 0 || expression.charAt(beforeMinus) == '(' || isBinaryOperator(expression.charAt(beforeMinus))) {
                start--;
            }
        }
        return start;
    }

    private static char prettyOperator(char operator) {
        switch (operator) {
            case '+':
                return '+';
            case '-':
                return '−';
            case '*':
                return '×';
            case '/':
                return '÷';
            case '^':
                return '^';
            default:
                return 0;
        }
    }

    private static boolean isBinaryOperator(char c) {
        return c == '+' || c == '−' || c == '×' || c == '÷' || c == '^';
    }

    private static boolean endsOperand(char c) {
        return Character.isDigit(c) || c == '.' || c == ')' || c == 'π' || c == 'e';
    }

    private static boolean isPostfix(char c) {
        return c == '!' || c == '%';
    }

    private static int countChar(char target, CharSequence text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == target) {
                count++;
            }
        }
        return count;
    }

    private static String autoClosed(String source) {
        int open = countChar('(', source);
        int close = countChar(')', source);
        if (close > open) {
            throw new EvaluationException();
        }
        if (open > close) {
            StringBuilder builder = new StringBuilder(source);
            for (int i = 0; i < open - close; i++) {
                builder.append(')');
            }
            return builder.toString();
        }
        return source;
    }

    public static String format(double value) {
        if (!Double.isFinite(value)) {
            throw new EvaluationException();
        }
        if (Math.abs(value) < 1e-12) {
            value = 0;
        }
        double absolute = Math.abs(value);
        if (absolute != 0 && (absolute >= 1e12 || absolute < 1e-9)) {
            String scientific = String.format(Locale.ROOT, "%.10E", value);
            int exponentIndex = scientific.indexOf('E');
            String mantissa = new BigDecimal(scientific.substring(0, exponentIndex)).stripTrailingZeros().toPlainString();
            return mantissa + scientific.substring(exponentIndex);
        }
        BigDecimal rounded = new BigDecimal(value, DISPLAY).stripTrailingZeros();
        if (rounded.scale() < 0) {
            rounded = rounded.setScale(0);
        }
        String text = rounded.toPlainString();
        return text.equals("-0") ? "0" : text;
    }

    private static final class EvaluationException extends RuntimeException {
    }

    private final class Parser {

        private final String source;
        private int position;

        private Parser(String source) {
            this.source = source.replace('−', '-').replace('×', '*').replace('÷', '/');
        }

        double parse() {
            if (source.isBlank()) {
                throw new EvaluationException();
            }
            double value = parseExpression();
            skipSpaces();
            if (position != source.length()) {
                throw new EvaluationException();
            }
            if (!Double.isFinite(value)) {
                throw new EvaluationException();
            }
            return value;
        }

        private double parseExpression() {
            double value = parseTerm();
            while (true) {
                skipSpaces();
                char c = peek();
                if (c == '+') {
                    position++;
                    value += parseTerm();
                } else if (c == '-') {
                    position++;
                    value -= parseTerm();
                } else {
                    break;
                }
            }
            return value;
        }

        private double parseTerm() {
            double value = parseUnary();
            while (true) {
                skipSpaces();
                char c = peek();
                if (c == '*') {
                    position++;
                    value *= parseUnary();
                } else if (c == '/') {
                    position++;
                    double divisor = parseUnary();
                    if (divisor == 0) {
                        throw new EvaluationException();
                    }
                    value /= divisor;
                } else if (startsImplicitFactor()) {
                    value *= parseUnary();
                } else {
                    break;
                }
            }
            return value;
        }

        private double parseUnary() {
            skipSpaces();
            char c = peek();
            if (c == '-') {
                position++;
                return -parseUnary();
            }
            if (c == '+') {
                position++;
                return parseUnary();
            }
            return parsePower();
        }

        private double parsePower() {
            double base = parsePostfix();
            skipSpaces();
            if (peek() == '^') {
                position++;
                double exponent = parseUnary();
                double result = Math.pow(base, exponent);
                if (!Double.isFinite(result)) {
                    throw new EvaluationException();
                }
                return result;
            }
            return base;
        }

        private double parsePostfix() {
            double value = parsePrimary();
            while (true) {
                skipSpaces();
                char c = peek();
                if (c == '!') {
                    position++;
                    value = factorial(value);
                } else if (c == '%') {
                    position++;
                    value /= 100.0;
                } else {
                    break;
                }
            }
            return value;
        }

        private double parsePrimary() {
            skipSpaces();
            if (position >= source.length()) {
                throw new EvaluationException();
            }
            String function = matchFunction();
            if (function != null) {
                double argument = parseExpression();
                skipSpaces();
                if (peek() != ')') {
                    throw new EvaluationException();
                }
                position++;
                return applyFunction(function, argument);
            }
            char c = source.charAt(position);
            if (c == '(') {
                position++;
                double value = parseExpression();
                skipSpaces();
                if (peek() != ')') {
                    throw new EvaluationException();
                }
                position++;
                return value;
            }
            if (c == 'π') {
                position++;
                return Math.PI;
            }
            if (c == 'e') {
                position++;
                return Math.E;
            }
            if (Character.isDigit(c) || c == '.') {
                return parseNumber();
            }
            throw new EvaluationException();
        }

        private String matchFunction() {
            for (String token : FUNCTION_TOKENS) {
                if (source.startsWith(token, position)) {
                    position += token.length();
                    return token.substring(0, token.length() - 1);
                }
            }
            return null;
        }

        private double parseNumber() {
            int start = position;
            boolean hasDigit = false;
            while (position < source.length() && Character.isDigit(source.charAt(position))) {
                position++;
                hasDigit = true;
            }
            if (position < source.length() && source.charAt(position) == '.') {
                position++;
                while (position < source.length() && Character.isDigit(source.charAt(position))) {
                    position++;
                    hasDigit = true;
                }
            }
            if (!hasDigit) {
                throw new EvaluationException();
            }
            if (position < source.length() && (source.charAt(position) == 'E' || source.charAt(position) == 'e')) {
                int save = position;
                position++;
                if (position < source.length() && (source.charAt(position) == '+' || source.charAt(position) == '-')) {
                    position++;
                }
                int exponentStart = position;
                while (position < source.length() && Character.isDigit(source.charAt(position))) {
                    position++;
                }
                if (position == exponentStart) {
                    position = save;
                }
            }
            try {
                return Double.parseDouble(source.substring(start, position));
            } catch (NumberFormatException exception) {
                throw new EvaluationException();
            }
        }

        private boolean startsImplicitFactor() {
            if (position >= source.length()) {
                return false;
            }
            for (String token : FUNCTION_TOKENS) {
                if (source.startsWith(token, position)) {
                    return true;
                }
            }
            char c = source.charAt(position);
            return c == '(' || c == 'π' || c == 'e' || Character.isDigit(c) || c == '.';
        }

        private double applyFunction(String name, double x) {
            double result;
            switch (name) {
                case "sin":
                    result = Math.sin(toRadians(x));
                    break;
                case "cos":
                    result = Math.cos(toRadians(x));
                    break;
                case "tan": {
                    double radians = toRadians(x);
                    if (Math.abs(Math.cos(radians)) < 1e-12) {
                        throw new EvaluationException();
                    }
                    result = Math.tan(radians);
                    break;
                }
                case "sin⁻¹":
                    checkUnitRange(x);
                    result = fromRadians(Math.asin(x));
                    break;
                case "cos⁻¹":
                    checkUnitRange(x);
                    result = fromRadians(Math.acos(x));
                    break;
                case "tan⁻¹":
                    result = fromRadians(Math.atan(x));
                    break;
                case "sinh":
                    result = Math.sinh(x);
                    break;
                case "cosh":
                    result = Math.cosh(x);
                    break;
                case "tanh":
                    result = Math.tanh(x);
                    break;
                case "sinh⁻¹": {
                    double sign = Math.signum(x);
                    result = sign * Math.log(Math.abs(x) + Math.sqrt(x * x + 1));
                    break;
                }
                case "cosh⁻¹":
                    if (x < 1) {
                        throw new EvaluationException();
                    }
                    result = Math.log(x + Math.sqrt(x * x - 1));
                    break;
                case "tanh⁻¹":
                    if (x <= -1 || x >= 1) {
                        throw new EvaluationException();
                    }
                    result = 0.5 * Math.log((1 + x) / (1 - x));
                    break;
                case "ln":
                    if (x <= 0) {
                        throw new EvaluationException();
                    }
                    result = Math.log(x);
                    break;
                case "log":
                    if (x <= 0) {
                        throw new EvaluationException();
                    }
                    result = Math.log10(x);
                    break;
                case "√":
                    if (x < 0) {
                        throw new EvaluationException();
                    }
                    result = Math.sqrt(x);
                    break;
                case "∛":
                    result = Math.cbrt(x);
                    break;
                case "eˣ":
                    result = Math.exp(x);
                    break;
                case "10ˣ":
                    result = Math.pow(10, x);
                    break;
                case "abs":
                    result = Math.abs(x);
                    break;
                case "floor":
                    result = Math.floor(x);
                    break;
                case "ceil":
                    result = Math.ceil(x);
                    break;
                case "round":
                    result = x >= 0 ? Math.floor(x + 0.5) : Math.ceil(x - 0.5);
                    break;
                default:
                    throw new EvaluationException();
            }
            if (!Double.isFinite(result)) {
                throw new EvaluationException();
            }
            return result;
        }

        private double toRadians(double value) {
            switch (angleMode) {
                case DEG:
                    return Math.toRadians(value);
                case GRAD:
                    return value * Math.PI / 200.0;
                default:
                    return value;
            }
        }

        private double fromRadians(double value) {
            switch (angleMode) {
                case DEG:
                    return Math.toDegrees(value);
                case GRAD:
                    return value * 200.0 / Math.PI;
                default:
                    return value;
            }
        }

        private void checkUnitRange(double value) {
            if (value < -1 || value > 1) {
                throw new EvaluationException();
            }
        }

        private double factorial(double value) {
            if (value < 0 || value > 170 || Math.abs(value - Math.rint(value)) > 1e-9) {
                throw new EvaluationException();
            }
            double result = 1;
            for (int i = 2; i <= (int) Math.rint(value); i++) {
                result *= i;
            }
            return result;
        }

        private char peek() {
            return position < source.length() ? source.charAt(position) : '\0';
        }

        private void skipSpaces() {
            while (position < source.length() && Character.isWhitespace(source.charAt(position))) {
                position++;
            }
        }
    }
}
