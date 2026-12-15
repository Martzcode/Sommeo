package com.sommeo.ui;

import com.sommeo.core.ScientificCalculatorEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

public class ScientificCalculatorView implements ModeView {

    private static final int COLUMNS = 6;
    private static final int ROWS = 8;

    private final ScientificCalculatorEngine engine = new ScientificCalculatorEngine();
    private final VBox root = new VBox();
    private final Label memoryIndicator = new Label("M");
    private final Label secondaryLabel = new Label();
    private final Label displayLabel = new Label();

    private final ToggleButton secondToggle = new ToggleButton("2nd");
    private final ToggleButton hypToggle = new ToggleButton("Hyp");
    private final Button angleButton = new Button("DEG");
    private final Button sinButton = new Button("sin");
    private final Button cosButton = new Button("cos");
    private final Button tanButton = new Button("tan");
    private final Button lnButton = new Button("ln");
    private final Button logButton = new Button("log");
    private final Button rootButton = new Button("√");
    private final Button cbrtButton = new Button("∛");

    public ScientificCalculatorView() {
        root.getStyleClass().add("mode-view");
        root.setPadding(new Insets(12));
        root.setFocusTraversable(true);

        VBox display = new VBox(4);
        display.getStyleClass().addAll("display", "scientific-display");
        display.setAlignment(Pos.CENTER_RIGHT);
        display.setPadding(new Insets(12, 16, 12, 16));

        memoryIndicator.getStyleClass().add("memory-indicator");
        memoryIndicator.setVisible(false);
        memoryIndicator.setManaged(false);

        HBox displayHeader = new HBox();
        displayHeader.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        secondaryLabel.getStyleClass().add("expression");
        displayHeader.getChildren().addAll(memoryIndicator, spacer, secondaryLabel);

        displayLabel.getStyleClass().addAll("display-value", "scientific-value");
        displayLabel.setMaxWidth(Double.MAX_VALUE);
        displayLabel.setAlignment(Pos.CENTER_RIGHT);
        display.getChildren().addAll(displayHeader, displayLabel);

        GridPane keypad = new GridPane();
        keypad.getStyleClass().add("keypad");
        keypad.setHgap(8);
        keypad.setVgap(8);
        VBox.setVgrow(keypad, Priority.ALWAYS);
        for (int i = 0; i < COLUMNS; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / COLUMNS);
            column.setHgrow(Priority.ALWAYS);
            keypad.getColumnConstraints().add(column);
        }
        for (int i = 0; i < ROWS; i++) {
            RowConstraints row = new RowConstraints();
            row.setMinHeight(42);
            row.setVgrow(Priority.ALWAYS);
            keypad.getRowConstraints().add(row);
        }

        // Ligne 0 : mémoire et Ans
        addButton(keypad, "MC", "memory", 0, 0, engine::memoryClear);
        addButton(keypad, "MR", "memory", 1, 0, engine::memoryRecall);
        addButton(keypad, "M+", "memory", 2, 0, engine::memoryAdd);
        addButton(keypad, "M−", "memory", 3, 0, engine::memorySubtract);
        addButton(keypad, "Ans", "function", 4, 0, engine::inputAnswer);
        addButton(keypad, "C", "function", 5, 0, engine::clear);

        // Ligne 1 : modificateurs et parenthèses
        configureButton(secondToggle, "function");
        secondToggle.setOnAction(event -> {
            updateFunctionLabels();
            refresh();
        });
        keypad.add(secondToggle, 0, 1);

        configureButton(hypToggle, "function");
        hypToggle.setOnAction(event -> {
            updateFunctionLabels();
            refresh();
        });
        keypad.add(hypToggle, 1, 1);

        configureButton(angleButton, "function");
        angleButton.getStyleClass().add("angle-button");
        angleButton.setTooltip(new Tooltip("Basculer Degrés / Radians / Gradians"));
        angleButton.setOnAction(event -> {
            engine.toggleAngleMode();
            angleButton.setText(engine.getAngleMode().name());
            refresh();
        });
        keypad.add(angleButton, 2, 1);

        addButton(keypad, "(", "function", 3, 1, engine::inputOpenParen);
        addButton(keypad, ")", "function", 4, 1, engine::inputCloseParen);
        addButton(keypad, "⌫", "function", 5, 1, engine::backspace);

        // Ligne 2 : trigonométrie, logarithmes, division
        configureButton(sinButton, "function");
        sinButton.setOnAction(event -> {
            String function;
            if (hypToggle.isSelected()) {
                function = secondToggle.isSelected() ? "sinh⁻¹(" : "sinh(";
            } else {
                function = secondToggle.isSelected() ? "sin⁻¹(" : "sin(";
            }
            engine.inputFunction(function);
            refresh();
        });
        keypad.add(sinButton, 0, 2);

        configureButton(cosButton, "function");
        cosButton.setOnAction(event -> {
            String function;
            if (hypToggle.isSelected()) {
                function = secondToggle.isSelected() ? "cosh⁻¹(" : "cosh(";
            } else {
                function = secondToggle.isSelected() ? "cos⁻¹(" : "cos(";
            }
            engine.inputFunction(function);
            refresh();
        });
        keypad.add(cosButton, 1, 2);

        configureButton(tanButton, "function");
        tanButton.setOnAction(event -> {
            String function;
            if (hypToggle.isSelected()) {
                function = secondToggle.isSelected() ? "tanh⁻¹(" : "tanh(";
            } else {
                function = secondToggle.isSelected() ? "tan⁻¹(" : "tan(";
            }
            engine.inputFunction(function);
            refresh();
        });
        keypad.add(tanButton, 2, 2);

        configureButton(lnButton, "function");
        lnButton.setOnAction(event -> {
            engine.inputFunction(secondToggle.isSelected() ? "eˣ(" : "ln(");
            refresh();
        });
        keypad.add(lnButton, 3, 2);

        configureButton(logButton, "function");
        logButton.setOnAction(event -> {
            engine.inputFunction(secondToggle.isSelected() ? "10ˣ(" : "log(");
            refresh();
        });
        keypad.add(logButton, 4, 2);

        addButton(keypad, "÷", "operator", 5, 2, () -> engine.inputOperator('/'));

        // Ligne 3 : racines, puissance, constantes, multiplication
        configureButton(rootButton, "function");
        rootButton.setOnAction(event -> {
            if (secondToggle.isSelected()) {
                engine.square();
            } else {
                engine.inputFunction("√(");
            }
            refresh();
        });
        keypad.add(rootButton, 0, 3);

        configureButton(cbrtButton, "function");
        cbrtButton.setOnAction(event -> {
            if (secondToggle.isSelected()) {
                engine.cube();
            } else {
                engine.inputFunction("∛(");
            }
            refresh();
        });
        keypad.add(cbrtButton, 1, 3);

        addButton(keypad, "xʸ", "function", 2, 3, () -> engine.inputOperator('^'));
        addButton(keypad, "π", "function", 3, 3, () -> engine.inputConstant('π'));
        addButton(keypad, "e", "function", 4, 3, () -> engine.inputConstant('e'));
        addButton(keypad, "×", "operator", 5, 3, () -> engine.inputOperator('*'));

        // Ligne 4 : chiffres 7-9, EXP, %, soustraction
        addButton(keypad, "7", "digit", 0, 4, () -> engine.inputDigit('7'));
        addButton(keypad, "8", "digit", 1, 4, () -> engine.inputDigit('8'));
        addButton(keypad, "9", "digit", 2, 4, () -> engine.inputDigit('9'));
        addButton(keypad, "EXP", "function", 3, 4, engine::inputExponent);
        addButton(keypad, "%", "function", 4, 4, () -> engine.applyPostfix('%'));
        addButton(keypad, "−", "operator", 5, 4, () -> engine.inputOperator('-'));

        // Ligne 5 : chiffres 4-6, inverse, valeur absolue, addition
        addButton(keypad, "4", "digit", 0, 5, () -> engine.inputDigit('4'));
        addButton(keypad, "5", "digit", 1, 5, () -> engine.inputDigit('5'));
        addButton(keypad, "6", "digit", 2, 5, () -> engine.inputDigit('6'));
        addButton(keypad, "1/x", "function", 3, 5, engine::reciprocal);
        addButton(keypad, "|x|", "function", 4, 5, () -> engine.inputFunction("abs("));
        addButton(keypad, "+", "operator", 5, 5, () -> engine.inputOperator('+'));

        // Ligne 6 : chiffres 1-3, signe, factorielle, égal
        addButton(keypad, "1", "digit", 0, 6, () -> engine.inputDigit('1'));
        addButton(keypad, "2", "digit", 1, 6, () -> engine.inputDigit('2'));
        addButton(keypad, "3", "digit", 2, 6, () -> engine.inputDigit('3'));
        addButton(keypad, "±", "function", 3, 6, engine::toggleSign);
        addButton(keypad, "!", "function", 4, 6, () -> engine.applyPostfix('!'));
        addButton(keypad, "=", "equals", 5, 6, engine::equals);

        // Ligne 7 : zéro, décimale, arrondis, carré
        addButton(keypad, "0", "digit", 0, 7, () -> engine.inputDigit('0'));
        addButton(keypad, ".", "digit", 1, 7, engine::inputDecimal);
        addButton(keypad, "⌊x⌋", "function", 2, 7, () -> engine.inputFunction("floor("));
        addButton(keypad, "⌈x⌉", "function", 3, 7, () -> engine.inputFunction("ceil("));
        addButton(keypad, "round", "function", 4, 7, () -> engine.inputFunction("round("));
        addButton(keypad, "x²", "function", 5, 7, engine::square);

        root.getChildren().addAll(display, keypad);
        updateFunctionLabels();
        refresh();
    }

    private void configureButton(ButtonBase button, String styleClass) {
        button.getStyleClass().addAll("calc-button", "compact", styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMaxHeight(Double.MAX_VALUE);
        button.setFocusTraversable(false);
    }

    private void addButton(GridPane keypad, String text, String styleClass, int column, int row, Runnable action) {
        Button button = new Button(text);
        configureButton(button, styleClass);
        button.setOnAction(event -> {
            action.run();
            refresh();
        });
        keypad.add(button, column, row);
    }

    private void updateFunctionLabels() {
        boolean second = secondToggle.isSelected();
        boolean hyp = hypToggle.isSelected();
        if (hyp) {
            sinButton.setText(second ? "sinh⁻¹" : "sinh");
            cosButton.setText(second ? "cosh⁻¹" : "cosh");
            tanButton.setText(second ? "tanh⁻¹" : "tanh");
        } else {
            sinButton.setText(second ? "sin⁻¹" : "sin");
            cosButton.setText(second ? "cos⁻¹" : "cos");
            tanButton.setText(second ? "tan⁻¹" : "tan");
        }
        lnButton.setText(second ? "eˣ" : "ln");
        logButton.setText(second ? "10ˣ" : "log");
        rootButton.setText(second ? "x²" : "√");
        cbrtButton.setText(second ? "x³" : "∛");
    }

    private void refresh() {
        String display = engine.getDisplay();
        displayLabel.setText(display);
        secondaryLabel.setText(engine.getSecondaryDisplay());
        memoryIndicator.setVisible(engine.hasMemory());
        memoryIndicator.setManaged(engine.hasMemory());
        displayLabel.getStyleClass().remove("display-value-long");
        if (display.length() > 16) {
            displayLabel.getStyleClass().add("display-value-long");
        }
    }

    @Override
    public Node getNode() {
        return root;
    }

    @Override
    public void handleKey(KeyEvent event) {
        boolean handled = true;
        KeyCode code = event.getCode();
        String text = event.getText();

        if (code == KeyCode.ENTER || (text != null && text.equals("="))) {
            engine.equals();
        } else if (code == KeyCode.BACK_SPACE) {
            engine.backspace();
        } else if (code == KeyCode.ESCAPE || code == KeyCode.DELETE) {
            engine.clear();
        } else if (code == KeyCode.ADD) {
            engine.inputOperator('+');
        } else if (code == KeyCode.SUBTRACT) {
            engine.inputOperator('-');
        } else if (code == KeyCode.MULTIPLY) {
            engine.inputOperator('*');
        } else if (code == KeyCode.DIVIDE) {
            engine.inputOperator('/');
        } else if (code == KeyCode.DECIMAL) {
            engine.inputDecimal();
        } else if (text != null && text.length() == 1) {
            handled = handleCharacter(text.charAt(0));
        } else if (code.isDigitKey()) {
            char digit = digitFromKey(code, text);
            if (digit != 0) {
                engine.inputDigit(digit);
            } else {
                handled = false;
            }
        } else {
            handled = false;
        }

        if (handled) {
            refresh();
            event.consume();
        }
    }

    private boolean handleCharacter(char ch) {
        if (ch >= '0' && ch <= '9') {
            engine.inputDigit(ch);
            return true;
        }
        switch (ch) {
            case '.':
            case ',':
                engine.inputDecimal();
                return true;
            case '+':
            case '-':
            case '*':
            case '/':
            case '^':
                engine.inputOperator(ch);
                return true;
            case '=':
                engine.equals();
                return true;
            case '%':
            case '!':
                engine.applyPostfix(ch);
                return true;
            case '(':
                engine.inputOpenParen();
                return true;
            case ')':
                engine.inputCloseParen();
                return true;
            default:
                return false;
        }
    }

    private static char digitFromKey(KeyCode code, String text) {
        if (text != null && text.length() == 1 && Character.isDigit(text.charAt(0))) {
            return text.charAt(0);
        }
        char last = code.getName().charAt(code.getName().length() - 1);
        return Character.isDigit(last) ? last : 0;
    }
}
