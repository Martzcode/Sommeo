package com.sommeo.ui;

import com.sommeo.core.CalculatorEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

public class NormalCalculatorView implements ModeView {

    private final CalculatorEngine engine = new CalculatorEngine();
    private final VBox root = new VBox();
    private final Label expressionLabel = new Label();
    private final Label displayLabel = new Label();

    public NormalCalculatorView() {
        root.getStyleClass().add("mode-view");
        root.setPadding(new Insets(12, 12, 12, 12));
        root.setFocusTraversable(true);

        VBox display = new VBox(6);
        display.getStyleClass().add("display");
        display.setAlignment(Pos.CENTER_RIGHT);
        display.setPadding(new Insets(18, 20, 18, 20));

        expressionLabel.getStyleClass().add("expression");
        displayLabel.getStyleClass().add("display-value");
        displayLabel.setMaxWidth(Double.MAX_VALUE);
        displayLabel.setAlignment(Pos.CENTER_RIGHT);
        display.getChildren().addAll(expressionLabel, displayLabel);

        GridPane keypad = new GridPane();
        keypad.getStyleClass().add("keypad");
        keypad.setHgap(10);
        keypad.setVgap(10);
        VBox.setVgrow(keypad, Priority.ALWAYS);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            column.setHgrow(Priority.ALWAYS);
            keypad.getColumnConstraints().add(column);
            RowConstraints row = new RowConstraints();
            row.setMinHeight(52);
            row.setVgrow(Priority.ALWAYS);
            keypad.getRowConstraints().add(row);
        }

        addButton(keypad, "C", "function", 0, 0, engine::clear);
        addButton(keypad, "⌫", "function", 0, 1, engine::backspace);
        addButton(keypad, "%", "function", 0, 2, engine::percent);
        addButton(keypad, "÷", "operator", 0, 3, () -> engine.inputOperator('/'));

        addButton(keypad, "7", "digit", 1, 0, () -> engine.inputDigit('7'));
        addButton(keypad, "8", "digit", 1, 1, () -> engine.inputDigit('8'));
        addButton(keypad, "9", "digit", 1, 2, () -> engine.inputDigit('9'));
        addButton(keypad, "×", "operator", 1, 3, () -> engine.inputOperator('*'));

        addButton(keypad, "4", "digit", 2, 0, () -> engine.inputDigit('4'));
        addButton(keypad, "5", "digit", 2, 1, () -> engine.inputDigit('5'));
        addButton(keypad, "6", "digit", 2, 2, () -> engine.inputDigit('6'));
        addButton(keypad, "−", "operator", 2, 3, () -> engine.inputOperator('-'));

        addButton(keypad, "1", "digit", 3, 0, () -> engine.inputDigit('1'));
        addButton(keypad, "2", "digit", 3, 1, () -> engine.inputDigit('2'));
        addButton(keypad, "3", "digit", 3, 2, () -> engine.inputDigit('3'));
        addButton(keypad, "+", "operator", 3, 3, () -> engine.inputOperator('+'));

        addButton(keypad, "±", "function", 4, 0, engine::toggleSign);
        addButton(keypad, "0", "digit", 4, 1, () -> engine.inputDigit('0'));
        addButton(keypad, ".", "digit", 4, 2, engine::inputDecimal);
        addButton(keypad, "=", "equals", 4, 3, engine::equals);

        root.getChildren().addAll(display, keypad);
        refresh();
    }

    private void addButton(GridPane keypad, String text, String styleClass, int row, int column, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("calc-button", styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMaxHeight(Double.MAX_VALUE);
        button.setFocusTraversable(false);
        button.setOnAction(event -> {
            action.run();
            refresh();
        });
        keypad.add(button, column, row);
    }

    private void refresh() {
        displayLabel.setText(engine.getDisplay());
        expressionLabel.setText(engine.getExpression());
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
        } else if (code == KeyCode.DECIMAL || (text != null && text.equals(","))) {
            engine.inputDecimal();
        } else if (code.isDigitKey()) {
            char digit = digitFromKey(code, text);
            if (digit != 0) {
                engine.inputDigit(digit);
            } else {
                handled = false;
            }
        } else if (text != null && text.length() == 1) {
            char ch = text.charAt(0);
            if (ch >= '0' && ch <= '9') {
                engine.inputDigit(ch);
            } else if (ch == '.') {
                engine.inputDecimal();
            } else if (ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '%') {
                if (ch == '%') {
                    engine.percent();
                } else {
                    engine.inputOperator(ch);
                }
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

    private static char digitFromKey(KeyCode code, String text) {
        if (text != null && text.length() == 1 && Character.isDigit(text.charAt(0))) {
            return text.charAt(0);
        }
        char last = code.getName().charAt(code.getName().length() - 1);
        return Character.isDigit(last) ? last : 0;
    }
}
