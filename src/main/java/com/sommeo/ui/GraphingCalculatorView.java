package com.sommeo.ui;

import com.sommeo.core.GraphExpression;
import com.sommeo.core.GraphViewport;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

public class GraphingCalculatorView implements ModeView {

    private static final Color[] CURVE_COLORS = {
            Color.web("#2563eb"),
            Color.web("#ea580c"),
            Color.web("#059669")
    };
    private static final String[] CURVE_NAMES = {"f₁", "f₂", "f₃"};
    private static final double GRID_TARGET_PIXELS = 76;

    private final VBox root = new VBox(8);
    private final Canvas canvas = new Canvas();
    private final StackPane canvasFrame = new StackPane();
    private final GraphViewport viewport = new GraphViewport();
    private final TextField[] functionFields = new TextField[CURVE_NAMES.length];
    private final GraphExpression[] expressions = new GraphExpression[CURVE_NAMES.length];
    private final Label statusLabel = new Label();
    private final Button angleButton = new Button("RAD");

    private GraphExpression.AngleMode angleMode = GraphExpression.AngleMode.RAD;
    private TextField activeField;
    private String expressionError = "";
    private Double hoverScreenX;
    private Double hoverScreenY;
    private boolean dragging;
    private double lastDragX;
    private double lastDragY;

    public GraphingCalculatorView() {
        root.getStyleClass().addAll("mode-view", "graphing-view");
        root.setPadding(new Insets(12));
        root.setFocusTraversable(true);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Tracé de fonctions");
        title.getStyleClass().add("graph-title");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        Label angleLabel = new Label("Angles");
        angleLabel.getStyleClass().add("tool-label");
        angleButton.getStyleClass().addAll("calc-button", "compact", "function", "graph-angle-button");
        angleButton.setFocusTraversable(false);
        angleButton.setTooltip(new Tooltip("Basculer les fonctions trigonométriques en radians ou degrés"));
        angleButton.setOnAction(event -> {
            angleMode = angleMode == GraphExpression.AngleMode.RAD
                    ? GraphExpression.AngleMode.DEG
                    : GraphExpression.AngleMode.RAD;
            angleButton.setText(angleMode.name());
            updateExpressions();
        });
        header.getChildren().addAll(title, headerSpacer, angleLabel, angleButton);

        VBox functions = new VBox(6);
        functions.getStyleClass().add("graph-functions");
        for (int i = 0; i < CURVE_NAMES.length; i++) {
            functions.getChildren().add(createFunctionRow(i));
        }

        HBox palette = new HBox(5);
        palette.getStyleClass().add("graph-palette");
        palette.setAlignment(Pos.CENTER_LEFT);
        addPaletteButton(palette, "x", "x");
        addPaletteButton(palette, "x²", "^2");
        addPaletteButton(palette, "x³", "^3");
        addPaletteButton(palette, "sin(", "sin(");
        addPaletteButton(palette, "cos(", "cos(");
        addPaletteButton(palette, "tan(", "tan(");
        addPaletteButton(palette, "ln(", "ln(");
        addPaletteButton(palette, "√(", "√(");
        addPaletteButton(palette, "π", "π");
        addPaletteButton(palette, "(", "(");
        addPaletteButton(palette, ")", ")");

        canvasFrame.getStyleClass().add("graph-canvas-frame");
        canvasFrame.setMinHeight(260);
        VBox.setVgrow(canvasFrame, Priority.ALWAYS);
        canvasFrame.getChildren().add(canvas);
        canvas.setCursor(Cursor.CROSSHAIR);
        canvasFrame.widthProperty().addListener((observable, oldValue, newValue) -> {
            canvas.setWidth(Math.max(0, newValue.doubleValue() - 2));
            draw();
        });
        canvasFrame.heightProperty().addListener((observable, oldValue, newValue) -> {
            canvas.setHeight(Math.max(0, newValue.doubleValue() - 2));
            draw();
        });
        installCanvasInteractions();

        HBox toolbar = new HBox(6);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        Button zoomOut = createToolButton("−", "Zoom arrière", () -> zoom(1 / 1.35));
        Button zoomIn = createToolButton("+", "Zoom avant", () -> zoom(1.35));
        Button recenter = createToolButton("Recentrer", "Revenir à la vue d'origine", this::resetView);
        Button clear = createToolButton("Effacer", "Effacer les fonctions", this::clearFunctions);
        Region toolbarSpacer = new Region();
        HBox.setHgrow(toolbarSpacer, Priority.ALWAYS);
        Label help = new Label("Molette : zoom · Glisser : déplacer · Double-clic : recentrer");
        help.getStyleClass().add("graph-help");
        toolbar.getChildren().addAll(zoomOut, zoomIn, recenter, clear, toolbarSpacer, help);

        statusLabel.getStyleClass().add("graph-status");
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        root.getChildren().addAll(header, functions, palette, canvasFrame, toolbar, statusLabel);
        functionFields[0].setText("x^2");
        activeField = functionFields[0];
        updateExpressions();
    }

    private Node createFunctionRow(int index) {
        HBox row = new HBox(7);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("graph-function-row");

        Region colorDot = new Region();
        colorDot.getStyleClass().add("graph-color-dot");
        colorDot.setMinSize(9, 9);
        colorDot.setPrefSize(9, 9);
        colorDot.setMaxSize(9, 9);
        colorDot.setStyle("-fx-background-color: " + toCssColor(CURVE_COLORS[index]) + ";");

        Label name = new Label(CURVE_NAMES[index] + "(x) =");
        name.getStyleClass().add("graph-function-name");
        name.setMinWidth(50);
        name.setPrefWidth(50);

        TextField field = new TextField();
        field.getStyleClass().add("graph-function-field");
        field.setPromptText(index == 0 ? "ex. x^2 - 2x + 1" : "Ajouter une fonction");
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= 160 ? change : null));
        field.focusedProperty().addListener((observable, oldValue, focused) -> {
            if (focused) {
                activeField = field;
            }
        });
        field.textProperty().addListener((observable, oldValue, newValue) -> updateExpressions());
        HBox.setHgrow(field, Priority.ALWAYS);
        functionFields[index] = field;

        row.getChildren().addAll(colorDot, name, field);
        return row;
    }

    private void addPaletteButton(HBox palette, String text, String insertion) {
        Button button = new Button(text);
        button.getStyleClass().add("graph-chip");
        button.setFocusTraversable(false);
        button.setOnAction(event -> insertIntoActiveField(insertion));
        palette.getChildren().add(button);
    }

    private void insertIntoActiveField(String insertion) {
        TextField field = activeField == null ? functionFields[0] : activeField;
        field.requestFocus();
        if (field.getSelection().getLength() > 0) {
            field.replaceSelection(insertion);
        } else {
            int caret = field.getCaretPosition();
            field.insertText(caret, insertion);
        }
        field.positionCaret(field.getCaretPosition());
    }

    private Button createToolButton(String text, String tooltip, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("graph-tool-button");
        button.setFocusTraversable(false);
        button.setTooltip(new Tooltip(tooltip));
        button.setOnAction(event -> action.run());
        return button;
    }

    private void installCanvasInteractions() {
        canvas.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            dragging = true;
            lastDragX = event.getX();
            lastDragY = event.getY();
            hoverScreenX = null;
            hoverScreenY = null;
            canvas.setCursor(Cursor.CLOSED_HAND);
            updateStatus();
        });

        canvas.setOnMouseDragged(event -> {
            if (!dragging) {
                return;
            }
            viewport.panByPixels(event.getX() - lastDragX, event.getY() - lastDragY);
            lastDragX = event.getX();
            lastDragY = event.getY();
            draw();
        });

        canvas.setOnMouseReleased(event -> {
            if (!dragging) {
                return;
            }
            dragging = false;
            canvas.setCursor(Cursor.CROSSHAIR);
            setHover(event.getX(), event.getY());
        });

        canvas.setOnMouseMoved(event -> {
            if (!dragging) {
                setHover(event.getX(), event.getY());
            }
        });

        canvas.setOnMouseExited(event -> {
            if (!dragging) {
                hoverScreenX = null;
                hoverScreenY = null;
                updateStatus();
                draw();
            }
        });

        canvas.setOnScroll(event -> {
            double factor = Math.pow(1.0015, -event.getDeltaY());
            viewport.zoomAt(factor, event.getX(), event.getY(), canvas.getWidth(), canvas.getHeight());
            updateStatus();
            draw();
            event.consume();
        });

        canvas.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                resetView();
            }
        });
    }

    private void setHover(double screenX, double screenY) {
        hoverScreenX = screenX;
        hoverScreenY = screenY;
        updateStatus();
        draw();
    }

    private void zoom(double factor) {
        viewport.zoomBy(factor);
        updateStatus();
        draw();
    }

    private void resetView() {
        viewport.reset();
        hoverScreenX = null;
        hoverScreenY = null;
        updateStatus();
        draw();
    }

    private void clearFunctions() {
        for (TextField field : functionFields) {
            field.clear();
        }
        activeField = functionFields[0];
        functionFields[0].requestFocus();
    }

    private void updateExpressions() {
        StringBuilder errors = new StringBuilder();
        for (int i = 0; i < functionFields.length; i++) {
            String text = functionFields[i].getText().trim();
            if (text.isEmpty()) {
                expressions[i] = null;
                continue;
            }
            try {
                expressions[i] = GraphExpression.compile(text, angleMode);
            } catch (IllegalArgumentException exception) {
                expressions[i] = null;
                if (!errors.isEmpty()) {
                    errors.append("  ·  ");
                }
                errors.append(CURVE_NAMES[i]).append(" : ").append(exception.getMessage());
            }
        }
        expressionError = errors.toString();
        updateStatus();
        draw();
    }

    private void updateStatus() {
        if (!expressionError.isEmpty()) {
            statusLabel.getStyleClass().add("graph-status-error");
            statusLabel.setText("Expression invalide — " + expressionError);
            return;
        }
        statusLabel.getStyleClass().remove("graph-status-error");
        if (hoverScreenX != null && hoverScreenY != null) {
            statusLabel.setText(buildTraceText());
            return;
        }
        statusLabel.setText("Glisser pour déplacer · Molette pour zoomer · Double-clic pour recentrer");
    }

    private String buildTraceText() {
        double x = viewport.toWorldX(hoverScreenX, canvas.getWidth());
        StringBuilder text = new StringBuilder("x = ").append(formatCoordinate(x));
        for (int i = 0; i < expressions.length; i++) {
            GraphExpression expression = expressions[i];
            if (expression == null) {
                continue;
            }
            double y = expression.evaluate(x);
            if (Double.isFinite(y)) {
                text.append("  ·  ").append(CURVE_NAMES[i]).append("(x) = ").append(formatCoordinate(y));
            }
        }
        return text.toString();
    }

    private void draw() {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        if (width < 2 || height < 2) {
            return;
        }
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.WHITE);
        graphics.fillRect(0, 0, width, height);
        drawGrid(graphics, width, height);
        drawCurves(graphics, width, height);
        drawHover(graphics, width, height);
    }

    private void drawGrid(GraphicsContext graphics, double width, double height) {
        double step = viewport.tickStep(GRID_TARGET_PIXELS);
        double minorStep = step / 5;

        drawGridLines(graphics, width, height, minorStep, Color.web("#f5f8fc"), 0.7);
        drawGridLines(graphics, width, height, step, Color.web("#e3e9f2"), 1.0);

        double axisX = viewport.toScreenX(0, width);
        double axisY = viewport.toScreenY(0, height);
        graphics.setStroke(Color.web("#94a3b8"));
        graphics.setLineWidth(1.3);
        if (axisX >= 0 && axisX <= width) {
            graphics.strokeLine(axisX, 0, axisX, height);
        }
        if (axisY >= 0 && axisY <= height) {
            graphics.strokeLine(0, axisY, width, axisY);
        }

        drawXLabels(graphics, width, height, step, axisY);
        drawYLabels(graphics, width, height, step, axisX, axisY);
    }

    private void drawGridLines(GraphicsContext graphics, double width, double height, double step,
                               Color color, double lineWidth) {
        if (!(step > 0)) {
            return;
        }
        double xMin = viewport.xMin(width);
        double xMax = viewport.xMax(width);
        double yMin = viewport.yMin(height);
        double yMax = viewport.yMax(height);
        graphics.setStroke(color);
        graphics.setLineWidth(lineWidth);

        double startX = Math.ceil(xMin / step) * step;
        for (double x = startX; x <= xMax + step * 1e-6; x += step) {
            double screenX = viewport.toScreenX(x, width);
            graphics.strokeLine(screenX, 0, screenX, height);
        }

        double startY = Math.ceil(yMin / step) * step;
        for (double y = startY; y <= yMax + step * 1e-6; y += step) {
            double screenY = viewport.toScreenY(y, height);
            graphics.strokeLine(0, screenY, width, screenY);
        }
    }

    private void drawXLabels(GraphicsContext graphics, double width, double height, double step, double axisY) {
        double xMin = viewport.xMin(width);
        double xMax = viewport.xMax(width);
        boolean belowAxis = axisY < height - 20;
        double labelY = belowAxis ? Math.max(axisY + 5, 4) : height - 5;
        graphics.setFont(Font.font("Segoe UI", 10));
        graphics.setFill(Color.web("#64748b"));
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.setTextBaseline(belowAxis ? VPos.TOP : VPos.BOTTOM);
        double start = Math.ceil(xMin / step) * step;
        for (double x = start; x <= xMax + step * 1e-6; x += step) {
            double screenX = viewport.toScreenX(x, width);
            if (screenX < 12 || screenX > width - 12) {
                continue;
            }
            graphics.fillText(GraphViewport.formatTick(x, step), screenX, labelY);
        }
    }

    private void drawYLabels(GraphicsContext graphics, double width, double height, double step,
                             double axisX, double axisY) {
        double yMin = viewport.yMin(height);
        double yMax = viewport.yMax(height);
        boolean axisVisible = axisX >= 0 && axisX <= width;
        boolean labelsLeft = axisVisible && axisX > 42;
        double labelX = axisVisible ? (labelsLeft ? axisX - 5 : axisX + 5) : 5;
        graphics.setFont(Font.font("Segoe UI", 10));
        graphics.setFill(Color.web("#64748b"));
        graphics.setTextAlign(labelsLeft ? TextAlignment.RIGHT : TextAlignment.LEFT);
        graphics.setTextBaseline(VPos.CENTER);
        double start = Math.ceil(yMin / step) * step;
        for (double y = start; y <= yMax + step * 1e-6; y += step) {
            if (Math.abs(y) < step * 1e-6 && axisY >= 0 && axisY <= height) {
                continue;
            }
            double screenY = viewport.toScreenY(y, height);
            if (screenY < 7 || screenY > height - 7) {
                continue;
            }
            graphics.fillText(GraphViewport.formatTick(y, step), labelX, screenY);
        }
    }

    private void drawCurves(GraphicsContext graphics, double width, double height) {
        for (int i = 0; i < expressions.length; i++) {
            GraphExpression expression = expressions[i];
            if (expression == null) {
                continue;
            }
            graphics.setStroke(CURVE_COLORS[i]);
            graphics.setLineWidth(2.2);
            graphics.beginPath();
            boolean started = false;
            double previousY = 0;
            double previousScreenY = 0;
            for (double screenX = 0; screenX <= width; screenX += 1) {
                double x = viewport.toWorldX(screenX, width);
                double y = expression.evaluate(x);
                double screenY = viewport.toScreenY(y, height);
                if (!Double.isFinite(y) || !Double.isFinite(screenY)) {
                    started = false;
                    continue;
                }
                if (!started) {
                    graphics.moveTo(screenX, screenY);
                    started = true;
                } else {
                    boolean jump = Math.abs(screenY - previousScreenY) > Math.max(height * 2, 400);
                    boolean asymptote = jump && Math.signum(y) != Math.signum(previousY);
                    if (asymptote) {
                        graphics.moveTo(screenX, screenY);
                    } else {
                        graphics.lineTo(screenX, screenY);
                    }
                }
                previousY = y;
                previousScreenY = screenY;
            }
            graphics.stroke();
        }
    }

    private void drawHover(GraphicsContext graphics, double width, double height) {
        if (hoverScreenX == null || hoverScreenY == null) {
            return;
        }
        graphics.setStroke(Color.web("#94a3b8"));
        graphics.setLineWidth(1);
        graphics.setLineDashes(4, 4);
        graphics.strokeLine(hoverScreenX, 0, hoverScreenX, height);
        graphics.strokeLine(0, hoverScreenY, width, hoverScreenY);
        graphics.setLineDashes();

        double x = viewport.toWorldX(hoverScreenX, width);
        for (int i = 0; i < expressions.length; i++) {
            GraphExpression expression = expressions[i];
            if (expression == null) {
                continue;
            }
            double y = expression.evaluate(x);
            double screenY = viewport.toScreenY(y, height);
            if (!Double.isFinite(y) || !Double.isFinite(screenY) || screenY < 0 || screenY > height) {
                continue;
            }
            graphics.setFill(CURVE_COLORS[i]);
            graphics.fillOval(hoverScreenX - 3.5, screenY - 3.5, 7, 7);
            graphics.setStroke(Color.WHITE);
            graphics.setLineWidth(1.5);
            graphics.strokeOval(hoverScreenX - 3.5, screenY - 3.5, 7, 7);
        }
    }

    private static String formatCoordinate(double value) {
        if (!Double.isFinite(value)) {
            return "—";
        }
        return GraphViewport.formatTick(value, 0.0001);
    }

    private static String toCssColor(Color color) {
        return String.format("#%02x%02x%02x",
                Math.round(color.getRed() * 255),
                Math.round(color.getGreen() * 255),
                Math.round(color.getBlue() * 255));
    }

    @Override
    public Node getNode() {
        return root;
    }
}
