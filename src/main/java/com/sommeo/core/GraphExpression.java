package com.sommeo.core;

import java.util.Locale;
import java.util.Set;

/**
 * Expression mathématique d'une fonction de x, compilée une fois puis évaluée
 * rapidement pour chaque point du tracé.
 */
public final class GraphExpression {

    public enum AngleMode {
        RAD, DEG
    }

    private static final Set<String> FUNCTIONS = Set.of(
            "sin", "cos", "tan",
            "asin", "acos", "atan",
            "sinh", "cosh", "tanh",
            "asinh", "acosh", "atanh",
            "ln", "log", "exp", "sqrt", "cbrt", "abs",
            "floor", "ceil", "round");

    private final String source;
    private final AngleMode angleMode;
    private final Node root;

    private GraphExpression(String source, AngleMode angleMode, Node root) {
        this.source = source;
        this.angleMode = angleMode;
        this.root = root;
    }

    public static GraphExpression compile(String source) {
        return compile(source, AngleMode.RAD);
    }

    public static GraphExpression compile(String source, AngleMode angleMode) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Expression vide");
        }
        AngleMode mode = angleMode == null ? AngleMode.RAD : angleMode;
        Parser parser = new Parser(source, mode);
        return new GraphExpression(source.trim(), mode, parser.parse());
    }

    public double evaluate(double x) {
        return root.evaluate(x);
    }

    public String getSource() {
        return source;
    }

    public AngleMode getAngleMode() {
        return angleMode;
    }

    private interface Node {
        double evaluate(double x);
    }

    private record ConstantNode(double value) implements Node {
        @Override
        public double evaluate(double x) {
            return value;
        }
    }

    private record VariableNode() implements Node {
        @Override
        public double evaluate(double x) {
            return x;
        }
    }

    private record UnaryNode(char operator, Node operand) implements Node {
        @Override
        public double evaluate(double x) {
            double value = operand.evaluate(x);
            return operator == '-' ? -value : value;
        }
    }

    private record BinaryNode(char operator, Node left, Node right) implements Node {
        @Override
        public double evaluate(double x) {
            double a = left.evaluate(x);
            double b = right.evaluate(x);
            return switch (operator) {
                case '+' -> a + b;
                case '-' -> a - b;
                case '*' -> a * b;
                case '/' -> a / b;
                case '^' -> Math.pow(a, b);
                default -> Double.NaN;
            };
        }
    }

    private record FunctionNode(String name, Node argument, AngleMode angleMode) implements Node {
        @Override
        public double evaluate(double x) {
            return apply(name, argument.evaluate(x), angleMode);
        }
    }

    private static double apply(String name, double value, AngleMode angleMode) {
        return switch (name) {
            case "sin" -> Math.sin(toRadians(value, angleMode));
            case "cos" -> Math.cos(toRadians(value, angleMode));
            case "tan" -> Math.tan(toRadians(value, angleMode));
            case "asin" -> fromRadians(Math.asin(value), angleMode);
            case "acos" -> fromRadians(Math.acos(value), angleMode);
            case "atan" -> fromRadians(Math.atan(value), angleMode);
            case "sinh" -> Math.sinh(value);
            case "cosh" -> Math.cosh(value);
            case "tanh" -> Math.tanh(value);
            case "asinh" -> Math.log(value + Math.sqrt(value * value + 1));
            case "acosh" -> value < 1 ? Double.NaN : Math.log(value + Math.sqrt(value * value - 1));
            case "atanh" -> Math.abs(value) >= 1 ? Double.NaN : 0.5 * Math.log((1 + value) / (1 - value));
            case "ln" -> Math.log(value);
            case "log" -> Math.log10(value);
            case "exp" -> Math.exp(value);
            case "sqrt" -> Math.sqrt(value);
            case "cbrt" -> Math.cbrt(value);
            case "abs" -> Math.abs(value);
            case "floor" -> Math.floor(value);
            case "ceil" -> Math.ceil(value);
            case "round" -> value >= 0 ? Math.floor(value + 0.5) : Math.ceil(value - 0.5);
            default -> Double.NaN;
        };
    }

    private static double toRadians(double value, AngleMode angleMode) {
        return angleMode == AngleMode.DEG ? Math.toRadians(value) : value;
    }

    private static double fromRadians(double value, AngleMode angleMode) {
        return angleMode == AngleMode.DEG ? Math.toDegrees(value) : value;
    }

    private static final class Parser {

        private final String source;
        private final AngleMode angleMode;
        private int position;

        private Parser(String source, AngleMode angleMode) {
            this.source = source;
            this.angleMode = angleMode;
        }

        private Node parse() {
            Node node = parseExpression();
            skipSpaces();
            if (position != source.length()) {
                throw error("Symbole inattendu");
            }
            return node;
        }

        private Node parseExpression() {
            Node left = parseTerm();
            while (true) {
                skipSpaces();
                char operator = peek();
                if (operator != '+' && operator != '-') {
                    return left;
                }
                position++;
                left = new BinaryNode(operator, left, parseTerm());
            }
        }

        private Node parseTerm() {
            Node left = parseUnary();
            while (true) {
                skipSpaces();
                char operator = peek();
                if (operator == '*' || operator == '/') {
                    position++;
                    left = new BinaryNode(operator, left, parseUnary());
                    continue;
                }
                if (!startsImplicitFactor()) {
                    return left;
                }
                left = new BinaryNode('*', left, parseUnary());
            }
        }

        private Node parseUnary() {
            skipSpaces();
            char c = peek();
            if (c == '+' || c == '-') {
                position++;
                return new UnaryNode(c, parseUnary());
            }
            return parsePower();
        }

        private Node parsePower() {
            Node base = parsePrimary();
            skipSpaces();
            if (peek() == '^') {
                position++;
                return new BinaryNode('^', base, parseUnary());
            }
            return base;
        }

        private Node parsePrimary() {
            skipSpaces();
            if (position >= source.length()) {
                throw error("Valeur attendue");
            }
            char c = source.charAt(position);
            if (c == '(') {
                position++;
                Node node = parseExpression();
                expect(')');
                return node;
            }
            if (c == 'π') {
                position++;
                return new ConstantNode(Math.PI);
            }
            if (c == '√') {
                position++;
                skipSpaces();
                expect('(');
                Node node = parseExpression();
                expect(')');
                return new FunctionNode("sqrt", node, angleMode);
            }
            if (Character.isDigit(c) || c == '.') {
                return parseNumber();
            }
            if (Character.isLetter(c)) {
                return parseIdentifier();
            }
            throw error("Caractère inattendu");
        }

        private Node parseIdentifier() {
            int start = position;
            while (position < source.length() && Character.isLetter(source.charAt(position))) {
                position++;
            }
            String name = source.substring(start, position).toLowerCase(Locale.ROOT);
            if (name.equals("x")) {
                return new VariableNode();
            }
            if (name.equals("pi")) {
                return new ConstantNode(Math.PI);
            }
            if (name.equals("e")) {
                return new ConstantNode(Math.E);
            }
            if (!FUNCTIONS.contains(name)) {
                throw error("Fonction ou constante inconnue : " + name);
            }
            skipSpaces();
            expect('(');
            Node argument = parseExpression();
            expect(')');
            return new FunctionNode(name, argument, angleMode);
        }

        private Node parseNumber() {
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
                throw error("Nombre invalide");
            }
            if (position < source.length()
                    && (source.charAt(position) == 'e' || source.charAt(position) == 'E')) {
                int save = position;
                position++;
                if (position < source.length()
                        && (source.charAt(position) == '+' || source.charAt(position) == '-')) {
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
                return new ConstantNode(Double.parseDouble(source.substring(start, position)));
            } catch (NumberFormatException exception) {
                throw error("Nombre invalide");
            }
        }

        private boolean startsImplicitFactor() {
            if (position >= source.length()) {
                return false;
            }
            char c = source.charAt(position);
            return c == '(' || c == 'π' || c == '√' || c == '.' || Character.isLetterOrDigit(c);
        }

        private void expect(char expected) {
            skipSpaces();
            if (peek() != expected) {
                throw error("« " + expected + " » attendu");
            }
            position++;
        }

        private char peek() {
            return position < source.length() ? source.charAt(position) : '\0';
        }

        private void skipSpaces() {
            while (position < source.length() && Character.isWhitespace(source.charAt(position))) {
                position++;
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " (position " + (position + 1) + ")");
        }
    }
}
