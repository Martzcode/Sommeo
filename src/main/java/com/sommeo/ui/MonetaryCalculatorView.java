package com.sommeo.ui;

import com.sommeo.core.Currency;
import com.sommeo.core.ExchangeRateService;
import com.sommeo.core.MoneyFormatter;
import com.sommeo.core.MonetaryCalculatorEngine;
import com.sommeo.core.MonetaryMath;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class MonetaryCalculatorView implements ModeView {

    private static final DateTimeFormatter RATE_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final long RATE_RETRY_DELAY_NANOS = 30_000_000_000L;

    private final MonetaryCalculatorEngine engine = new MonetaryCalculatorEngine();
    private final ExchangeRateService rateService = new ExchangeRateService();
    private ExchangeRateService.RateSnapshot latestSnapshot;
    private boolean refreshInProgress;
    private boolean lastRefreshFailed;
    private long lastRefreshAttemptNanos;
    private final VBox root = new VBox(8);
    private final ComboBox<Currency> currencyCombo = new ComboBox<>();
    private final Label expressionLabel = new Label();
    private final Label displayLabel = new Label();

    private final ToggleGroup toolGroup = new ToggleGroup();
    private final ToggleButton standardTab = createToolTab("Calculs");
    private final ToggleButton vatTab = createToolTab("TVA");
    private final ToggleButton marginTab = createToolTab("Marge");
    private final ToggleButton splitTab = createToolTab("Partage");
    private final ToggleButton currencyTab = createToolTab("Devise");
    private final StackPane toolContainer = new StackPane();
    private final GridPane standardPanel = buildStandardPanel();

    // TVA
    private final VBox vatPanel = new VBox(8);
    private final TextField vatAmountField = new TextField();
    private final ComboBox<String> vatRateCombo = new ComboBox<>();
    private final Label vatResultLabel = new Label();
    private final Label vatDetailLabel = new Label();

    // Marge
    private final VBox marginPanel = new VBox(8);
    private final TextField marginPurchaseField = new TextField();
    private final TextField marginSaleField = new TextField();
    private final ComboBox<String> marginModeCombo = new ComboBox<>();
    private final TextField marginValueField = new TextField();
    private final Label marginResultLabel = new Label();
    private final Label marginDetailLabel = new Label();

    // Partage
    private final VBox splitPanel = new VBox(8);
    private final TextField splitAmountField = new TextField();
    private final TextField splitPartsField = new TextField();
    private final Label splitResultLabel = new Label();
    private final Label splitDetailLabel = new Label();

    // Devise
    private final VBox currencyPanel = new VBox(8);
    private final TextField conversionAmountField = new TextField();
    private final ComboBox<Currency> conversionFromCombo = new ComboBox<>();
    private final ComboBox<Currency> conversionToCombo = new ComboBox<>();
    private final Button conversionButton = createActionButton("Convertir", false, this::startConversion);
    private final Label conversionStatusLabel = new Label();
    private final Label conversionResultLabel = new Label();
    private final Label conversionDetailLabel = new Label();

    public MonetaryCalculatorView() {
        root.getStyleClass().add("mode-view");
        root.setPadding(new Insets(12, 12, 12, 12));
        root.setFocusTraversable(true);

        VBox display = new VBox(4);
        display.getStyleClass().addAll("display", "monetary-display");
        display.setAlignment(Pos.CENTER_RIGHT);
        display.setPadding(new Insets(10, 16, 12, 16));

        currencyCombo.getItems().setAll(Currency.values());
        currencyCombo.setValue(Currency.EUR);
        currencyCombo.getStyleClass().add("monetary-currency");
        currencyCombo.setPrefWidth(112);
        currencyCombo.setFocusTraversable(false);
        currencyCombo.setOnAction(event -> {
            if (currencyCombo.getValue() != null) {
                engine.setCurrency(currencyCombo.getValue());
                refresh();
            }
        });

        expressionLabel.getStyleClass().add("expression");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox displayHeader = new HBox(8, currencyCombo, spacer, expressionLabel);
        displayHeader.setAlignment(Pos.CENTER_LEFT);

        displayLabel.getStyleClass().addAll("display-value", "monetary-value");
        displayLabel.setMaxWidth(Double.MAX_VALUE);
        displayLabel.setAlignment(Pos.CENTER_RIGHT);
        display.getChildren().addAll(displayHeader, displayLabel);

        HBox tabs = new HBox(6);
        for (ToggleButton tab : new ToggleButton[] {standardTab, vatTab, marginTab, splitTab, currencyTab}) {
            HBox.setHgrow(tab, Priority.ALWAYS);
            tab.setMaxWidth(Double.MAX_VALUE);
            tabs.getChildren().add(tab);
        }

        buildVatPanel();
        buildMarginPanel();
        buildSplitPanel();
        buildCurrencyPanel();

        toolContainer.getStyleClass().add("tool-container");
        toolContainer.setAlignment(Pos.TOP_CENTER);
        VBox.setVgrow(toolContainer, Priority.ALWAYS);
        toolContainer.getChildren().setAll(standardPanel);

        toolGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                if (oldToggle != null) {
                    oldToggle.setSelected(true);
                }
                return;
            }
            showTool((ToggleButton) newToggle);
        });
        standardTab.setSelected(true);

        root.getChildren().addAll(display, tabs, toolContainer);
        refresh();
        refreshRatesIfNeeded(true);
    }

    private ToggleButton createToolTab(String text) {
        ToggleButton tab = new ToggleButton(text);
        tab.setToggleGroup(toolGroup);
        tab.getStyleClass().addAll("calc-button", "compact", "function", "tool-tab");
        tab.setFocusTraversable(false);
        tab.setMaxHeight(Double.MAX_VALUE);
        return tab;
    }

    private GridPane buildStandardPanel() {
        GridPane keypad = new GridPane();
        keypad.getStyleClass().add("keypad");
        keypad.setHgap(8);
        keypad.setVgap(8);
        for (int i = 0; i < 5; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(20);
            column.setHgrow(Priority.ALWAYS);
            keypad.getColumnConstraints().add(column);
        }
        for (int i = 0; i < 5; i++) {
            RowConstraints row = new RowConstraints();
            row.setMinHeight(44);
            row.setVgrow(Priority.ALWAYS);
            keypad.getRowConstraints().add(row);
        }

        addKeyButton(keypad, "C", "function", 0, 0, 1, engine::clear);
        addKeyButton(keypad, "±", "function", 1, 0, 1, engine::toggleSign);
        addKeyButton(keypad, "%", "function", 2, 0, 1, engine::percent);
        addKeyButton(keypad, "⌫", "function", 3, 0, 1, engine::backspace);
        addKeyButton(keypad, "÷", "operator", 4, 0, 1, () -> engine.inputOperator('/'));

        addKeyButton(keypad, "7", "digit", 0, 1, 1, () -> engine.inputDigit('7'));
        addKeyButton(keypad, "8", "digit", 1, 1, 1, () -> engine.inputDigit('8'));
        addKeyButton(keypad, "9", "digit", 2, 1, 1, () -> engine.inputDigit('9'));
        addKeyButton(keypad, "00", "function", 3, 1, 1, engine::inputDoubleZero);
        addKeyButton(keypad, "×", "operator", 4, 1, 1, () -> engine.inputOperator('*'));

        addKeyButton(keypad, "4", "digit", 0, 2, 1, () -> engine.inputDigit('4'));
        addKeyButton(keypad, "5", "digit", 1, 2, 1, () -> engine.inputDigit('5'));
        addKeyButton(keypad, "6", "digit", 2, 2, 1, () -> engine.inputDigit('6'));
        addKeyButton(keypad, "000", "function", 3, 2, 1, () -> {
            engine.inputDigit('0');
            engine.inputDigit('0');
            engine.inputDigit('0');
        });
        addKeyButton(keypad, "−", "operator", 4, 2, 1, () -> engine.inputOperator('-'));

        addKeyButton(keypad, "1", "digit", 0, 3, 1, () -> engine.inputDigit('1'));
        addKeyButton(keypad, "2", "digit", 1, 3, 1, () -> engine.inputDigit('2'));
        addKeyButton(keypad, "3", "digit", 2, 3, 1, () -> engine.inputDigit('3'));
        addKeyButton(keypad, ",", "digit", 3, 3, 1, engine::inputDecimal);
        addKeyButton(keypad, "+", "operator", 4, 3, 1, () -> engine.inputOperator('+'));

        addKeyButton(keypad, "=", "equals", 0, 4, 5, engine::equals);
        return keypad;
    }

    private void buildVatPanel() {
        configurePanel(vatPanel);
        vatAmountField.getStyleClass().add("tool-field");
        vatRateCombo.getStyleClass().add("tool-field");
        vatRateCombo.getItems().setAll("20", "10", "5,5", "2,1");
        vatRateCombo.setEditable(true);
        vatRateCombo.setValue("20");
        vatRateCombo.setMaxWidth(Double.MAX_VALUE);

        GridPane form = createForm();
        addFormRow(form, 0, "Montant", vatAmountField);
        addFormRow(form, 1, "Taux TVA (%)", vatRateCombo);

        Button toTtc = createActionButton("HT → TTC", false, () -> applyVat(true));
        Button toHt = createActionButton("TTC → HT", true, () -> applyVat(false));
        HBox actions = new HBox(8, toTtc, toHt);
        HBox.setHgrow(toTtc, Priority.ALWAYS);
        HBox.setHgrow(toHt, Priority.ALWAYS);

        configureResultLabel(vatResultLabel);
        configureDetailLabel(vatDetailLabel);
        vatPanel.getChildren().addAll(createHeading("Calcul de TVA"), form, actions, vatResultLabel, vatDetailLabel);
    }

    private void buildMarginPanel() {
        configurePanel(marginPanel);
        marginPurchaseField.getStyleClass().add("tool-field");
        marginSaleField.getStyleClass().add("tool-field");
        marginValueField.getStyleClass().add("tool-field");
        marginModeCombo.getStyleClass().add("tool-field");
        marginModeCombo.getItems().setAll("Marge (%)", "Coefficient");
        marginModeCombo.setValue("Marge (%)");
        marginModeCombo.setMaxWidth(Double.MAX_VALUE);
        marginValueField.setText("0");

        GridPane form = createForm();
        addFormRow(form, 0, "Prix d'achat HT", marginPurchaseField);
        addFormRow(form, 1, "Prix de vente HT", marginSaleField);
        addFormRow(form, 2, "Calcul", marginModeCombo);
        addFormRow(form, 3, "Valeur", marginValueField);

        Button analyze = createActionButton("Marge & coefficient", false, this::calculateMargin);
        Button salePrice = createActionButton("Calculer PV", true, this::calculateSalePrice);
        HBox actions = new HBox(8, analyze, salePrice);
        HBox.setHgrow(analyze, Priority.ALWAYS);
        HBox.setHgrow(salePrice, Priority.ALWAYS);

        configureResultLabel(marginResultLabel);
        configureDetailLabel(marginDetailLabel);
        marginPanel.getChildren().addAll(createHeading("Marge & coefficient"), form, actions, marginResultLabel, marginDetailLabel);
    }

    private void buildSplitPanel() {
        configurePanel(splitPanel);
        splitAmountField.getStyleClass().add("tool-field");
        splitPartsField.getStyleClass().add("tool-field");
        splitPartsField.setText("2");

        GridPane form = createForm();
        addFormRow(form, 0, "Montant", splitAmountField);
        addFormRow(form, 1, "Nombre de parts", splitPartsField);

        Button split = createActionButton("Partager", false, this::splitAmount);
        configureResultLabel(splitResultLabel);
        configureDetailLabel(splitDetailLabel);
        splitPanel.getChildren().addAll(createHeading("Partage en parts"), form, split, splitResultLabel, splitDetailLabel);
    }

    private void buildCurrencyPanel() {
        configurePanel(currencyPanel);
        conversionAmountField.getStyleClass().add("tool-field");
        conversionFromCombo.getStyleClass().add("tool-field");
        conversionToCombo.getStyleClass().add("tool-field");
        conversionFromCombo.getItems().setAll(Currency.values());
        conversionToCombo.getItems().setAll(Currency.values());
        conversionFromCombo.setValue(Currency.EUR);
        conversionToCombo.setValue(Currency.USD);
        conversionFromCombo.setMaxWidth(Double.MAX_VALUE);
        conversionToCombo.setMaxWidth(Double.MAX_VALUE);

        GridPane form = createForm();
        addFormRow(form, 0, "Montant", conversionAmountField);
        addFormRow(form, 1, "De", conversionFromCombo);
        addFormRow(form, 2, "Vers", conversionToCombo);

        conversionStatusLabel.getStyleClass().add("tool-hint");
        conversionStatusLabel.setText("Mise à jour des taux en ligne…");
        configureResultLabel(conversionResultLabel);
        configureDetailLabel(conversionDetailLabel);
        currencyPanel.getChildren().addAll(
                createHeading("Conversion de devises"),
                form,
                conversionButton,
                conversionStatusLabel,
                conversionResultLabel,
                conversionDetailLabel);
    }

    private void showTool(ToggleButton tab) {
        if (tab == standardTab) {
            toolContainer.getChildren().setAll(standardPanel);
            root.requestFocus();
            return;
        }
        if (tab == vatTab) {
            vatAmountField.setText(engine.getEditableAmount());
            clearToolMessages(vatResultLabel, vatDetailLabel);
            toolContainer.getChildren().setAll(vatPanel);
        } else if (tab == marginTab) {
            marginPurchaseField.setText(engine.getEditableAmount());
            clearToolMessages(marginResultLabel, marginDetailLabel);
            toolContainer.getChildren().setAll(marginPanel);
        } else if (tab == splitTab) {
            splitAmountField.setText(engine.getEditableAmount());
            clearToolMessages(splitResultLabel, splitDetailLabel);
            toolContainer.getChildren().setAll(splitPanel);
        } else if (tab == currencyTab) {
            conversionAmountField.setText(engine.getEditableAmount());
            Currency current = engine.getCurrency();
            conversionFromCombo.setValue(current);
            if (conversionToCombo.getValue() == null || conversionToCombo.getValue() == current) {
                conversionToCombo.setValue(current == Currency.EUR ? Currency.USD : Currency.EUR);
            }
            clearToolMessages(conversionResultLabel, conversionDetailLabel);
            conversionButton.setDisable(false);
            toolContainer.getChildren().setAll(currencyPanel);
            updateRateStatus();
            refreshRatesIfNeeded(false);
        }
    }

    private void refreshRatesIfNeeded(boolean force) {
        if (refreshInProgress) {
            return;
        }
        ExchangeRateService.RateSnapshot knownSnapshot = rateService.getLastSnapshot();
        if (!force) {
            if (knownSnapshot != null && !lastRefreshFailed) {
                return;
            }
            long now = System.nanoTime();
            if (lastRefreshAttemptNanos != 0 && now - lastRefreshAttemptNanos < RATE_RETRY_DELAY_NANOS) {
                return;
            }
        }
        if (knownSnapshot != null) {
            latestSnapshot = knownSnapshot;
        }
        refreshInProgress = true;
        lastRefreshAttemptNanos = System.nanoTime();
        updateRateStatus();
        CompletableFuture.supplyAsync(() -> {
            try {
                return rateService.refresh();
            } catch (IOException exception) {
                throw new CompletionException(exception);
            }
        }).whenComplete((snapshot, error) -> Platform.runLater(() -> {
            refreshInProgress = false;
            if (error != null) {
                lastRefreshFailed = true;
                latestSnapshot = rateService.getLastSnapshot();
            } else {
                lastRefreshFailed = false;
                latestSnapshot = snapshot;
            }
            updateRateStatus();
        }));
    }

    private void updateRateStatus() {
        if (refreshInProgress) {
            conversionStatusLabel.setText("Mise à jour des taux en ligne…");
            return;
        }
        ExchangeRateService.RateSnapshot snapshot = latestSnapshot;
        if (snapshot == null) {
            snapshot = rateService.getLastSnapshot();
            latestSnapshot = snapshot;
        }
        if (snapshot == null) {
            conversionStatusLabel.setText("Hors ligne — taux indisponible");
        } else if (lastRefreshFailed) {
            conversionStatusLabel.setText("Hors ligne — dernier taux BCE du " + RATE_DATE_FORMAT.format(snapshot.date()));
        } else {
            conversionStatusLabel.setText("Taux BCE à jour du " + RATE_DATE_FORMAT.format(snapshot.date()));
        }
    }

    private void applyVat(boolean fromExclTax) {
        try {
            BigDecimal amount = parseAmount(vatAmountField.getText(), "Montant");
            BigDecimal rate = parseRate(vatRateCombo.getEditor().getText());
            MonetaryMath.VatBreakdown breakdown = fromExclTax
                    ? MonetaryMath.fromExclTax(amount, rate)
                    : MonetaryMath.fromInclTax(amount, rate);
            Currency currency = engine.getCurrency();
            BigDecimal result = fromExclTax ? breakdown.inclTax() : breakdown.exclTax();
            engine.setValue(result, fromExclTax ? "HT → TTC" : "TTC → HT");
            refresh();
            vatResultLabel.setText((fromExclTax ? "TTC : " : "HT : ") + MoneyFormatter.format(result, currency));
            vatDetailLabel.setText("HT " + MoneyFormatter.format(breakdown.exclTax(), currency)
                    + "  ·  TVA (" + MoneyFormatter.formatRate(rate) + " %) " + MoneyFormatter.format(breakdown.vat(), currency)
                    + "  ·  TTC " + MoneyFormatter.format(breakdown.inclTax(), currency));
        } catch (IllegalArgumentException exception) {
            setToolError(vatResultLabel, vatDetailLabel, exception.getMessage());
        }
    }

    private void calculateMargin() {
        try {
            BigDecimal purchase = parseAmount(marginPurchaseField.getText(), "Prix d'achat");
            BigDecimal sale = parseAmount(marginSaleField.getText(), "Prix de vente");
            MonetaryMath.MarginResult margin = MonetaryMath.analyzeMargin(purchase, sale);
            Currency currency = engine.getCurrency();
            engine.setValue(margin.marginAmount(), "Marge");
            refresh();
            marginResultLabel.setText("Marge : " + MoneyFormatter.format(margin.marginAmount(), currency));
            marginDetailLabel.setText("Taux de marge " + MoneyFormatter.formatRate(margin.marginRate()) + " %"
                    + "  ·  Taux de marque " + MoneyFormatter.formatRate(margin.markupRate()) + " %"
                    + "  ·  Coefficient " + MoneyFormatter.formatRate(margin.coefficient()));
        } catch (IllegalArgumentException exception) {
            setToolError(marginResultLabel, marginDetailLabel, exception.getMessage());
        }
    }

    private void calculateSalePrice() {
        try {
            BigDecimal purchase = parseAmount(marginPurchaseField.getText(), "Prix d'achat");
            boolean coefficientMode = marginModeCombo.getSelectionModel().getSelectedIndex() == 1;
            BigDecimal sale;
            if (coefficientMode) {
                BigDecimal coefficient = parseAmount(marginValueField.getText(), "Coefficient");
                sale = MonetaryMath.saleFromCoefficient(purchase, coefficient);
                marginSaleField.setText(MoneyFormatter.formatPlain(sale));
            } else {
                BigDecimal rate = parseRate(marginValueField.getText());
                sale = MonetaryMath.saleFromMarginRate(purchase, rate);
                marginSaleField.setText(MoneyFormatter.formatPlain(sale));
            }
            Currency currency = engine.getCurrency();
            engine.setValue(sale, "Prix de vente HT");
            refresh();
            marginResultLabel.setText("Prix de vente HT : " + MoneyFormatter.format(sale, currency));
            marginDetailLabel.setText("Prix d'achat " + MoneyFormatter.format(purchase, currency)
                    + "  ·  " + (coefficientMode ? "coefficient " + MoneyFormatter.formatRate(parseAmount(marginValueField.getText(), "Coefficient"))
                    : "marge " + MoneyFormatter.formatRate(parseRate(marginValueField.getText())) + " %"));
        } catch (IllegalArgumentException exception) {
            setToolError(marginResultLabel, marginDetailLabel, exception.getMessage());
        }
    }

    private void splitAmount() {
        try {
            BigDecimal amount = parseAmount(splitAmountField.getText(), "Montant");
            int parts = parseParts(splitPartsField.getText());
            MonetaryMath.SplitResult split = MonetaryMath.split(amount, parts);
            Currency currency = engine.getCurrency();
            engine.setValue(split.baseShare(), "Part / " + parts);
            refresh();
            if (split.higherShareCount() == 0) {
                splitResultLabel.setText(parts + (parts > 1 ? " parts de " : " part de ") + MoneyFormatter.format(split.baseShare(), currency));
                splitDetailLabel.setText("Total : " + MoneyFormatter.format(split.total(), currency));
            } else {
                int baseCount = parts - split.higherShareCount();
                splitResultLabel.setText(split.higherShareCount() + " × " + MoneyFormatter.format(split.higherShare(), currency)
                        + " + " + baseCount + " × " + MoneyFormatter.format(split.baseShare(), currency));
                splitDetailLabel.setText("Total : " + MoneyFormatter.format(split.total(), currency)
                        + "  ·  écart de 0,01 " + currency.getSymbol() + " entre les parts");
            }
        } catch (IllegalArgumentException exception) {
            setToolError(splitResultLabel, splitDetailLabel, exception.getMessage());
        }
    }

    private void startConversion() {
        final Currency from = conversionFromCombo.getValue();
        final Currency to = conversionToCombo.getValue();
        if (from == null || to == null) {
            setToolError(conversionResultLabel, conversionDetailLabel, "Sélectionnez deux devises");
            return;
        }
        final BigDecimal amount;
        try {
            amount = parseAmount(conversionAmountField.getText(), "Montant");
        } catch (IllegalArgumentException exception) {
            setToolError(conversionResultLabel, conversionDetailLabel, exception.getMessage());
            return;
        }
        conversionButton.setDisable(true);
        clearToolMessages(conversionResultLabel, conversionDetailLabel);

        CompletableFuture.supplyAsync(() -> {
            try {
                return rateService.convert(amount, from, to);
            } catch (IOException exception) {
                throw new CompletionException(exception);
            }
        }).whenComplete((result, error) -> Platform.runLater(() -> {
            conversionButton.setDisable(false);
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
                conversionStatusLabel.setText("Taux indisponible");
                setToolError(conversionResultLabel, conversionDetailLabel,
                        cause.getMessage() == null ? "Vérifiez votre connexion Internet." : cause.getMessage());
                return;
            }
            Currency target = result.targetCurrency();
            engine.setCurrency(target);
            engine.setValue(result.convertedAmount(),
                    MoneyFormatter.format(result.sourceAmount(), result.sourceCurrency()) + " → " + target.getCode());
            refresh();
            if (!result.fromStoredRates()) {
                lastRefreshFailed = false;
                lastRefreshAttemptNanos = System.nanoTime();
                latestSnapshot = rateService.getLastSnapshot();
            }
            updateRateStatus();
            conversionResultLabel.setText("= " + MoneyFormatter.format(result.convertedAmount(), target));
            if (from == to) {
                conversionDetailLabel.setText("Aucune conversion nécessaire");
            } else {
                conversionDetailLabel.setText("1 " + from.getCode() + " = " + MoneyFormatter.formatRate(result.rate()) + " " + to.getCode()
                        + "  ·  taux BCE du " + RATE_DATE_FORMAT.format(result.rateDate()));
            }
            if (lastRefreshFailed) {
                refreshRatesIfNeeded(false);
            }
        }));
    }

    private void refresh() {
        String display = engine.getDisplay();
        displayLabel.setText(display);
        expressionLabel.setText(engine.getExpression());
        displayLabel.getStyleClass().remove("display-value-long");
        if (display.length() > 15) {
            displayLabel.getStyleClass().add("display-value-long");
        }
        if (currencyCombo.getValue() != engine.getCurrency()) {
            currencyCombo.setValue(engine.getCurrency());
        }
    }

    private void addKeyButton(GridPane keypad, String text, String styleClass, int column, int row, int columnSpan, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("calc-button", "compact", styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMaxHeight(Double.MAX_VALUE);
        button.setFocusTraversable(false);
        button.setOnAction(event -> {
            action.run();
            refresh();
        });
        keypad.add(button, column, row, columnSpan, 1);
    }

    private static void configurePanel(VBox panel) {
        panel.getStyleClass().add("tool-panel");
        panel.setPadding(new Insets(4, 2, 2, 2));
    }

    private static Label createHeading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("tool-heading");
        return heading;
    }

    private static GridPane createForm() {
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(7);
        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(112);
        labelColumn.setPrefWidth(112);
        ColumnConstraints fieldColumn = new ColumnConstraints();
        fieldColumn.setHgrow(Priority.ALWAYS);
        fieldColumn.setFillWidth(true);
        form.getColumnConstraints().addAll(labelColumn, fieldColumn);
        return form;
    }

    private static void addFormRow(GridPane form, int row, String labelText, Control control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("tool-label");
        control.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(control, Priority.ALWAYS);
        form.add(label, 0, row);
        form.add(control, 1, row);
    }

    private static Button createActionButton(String text, boolean secondary, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("calc-button", "tool-action");
        if (secondary) {
            button.getStyleClass().add("secondary");
        }
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMaxHeight(Double.MAX_VALUE);
        button.setFocusTraversable(false);
        button.setOnAction(event -> action.run());
        return button;
    }

    private static void configureResultLabel(Label label) {
        label.getStyleClass().add("tool-result");
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
    }

    private static void configureDetailLabel(Label label) {
        label.getStyleClass().add("tool-detail");
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
    }

    private static void clearToolMessages(Label result, Label detail) {
        result.setText("");
        detail.setText("");
    }

    private static void setToolError(Label result, Label detail, String message) {
        result.setText("Erreur");
        detail.setText(message == null || message.isBlank() ? "Valeur invalide" : message);
    }

    private static BigDecimal parseAmount(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(fieldName + " requis");
        }
        String cleaned = text.trim()
                .replace("\u00A0", "")
                .replace(" ", "")
                .replace("€", "")
                .replace("$", "")
                .replace("£", "")
                .replace(",", ".");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " invalide");
        }
    }

    private static BigDecimal parseRate(String text) {
        BigDecimal rate = parseAmount(text == null ? null : text.replace("%", ""), "Taux");
        if (rate.signum() < 0) {
            throw new IllegalArgumentException("Le taux ne peut pas être négatif");
        }
        return rate;
    }

    private static int parseParts(String text) {
        try {
            int parts = Integer.parseInt(text == null ? "" : text.trim());
            if (parts < 1 || parts > 999) {
                throw new IllegalArgumentException("Nombre de parts invalide (1 à 999)");
            }
            return parts;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Nombre de parts invalide (1 à 999)");
        }
    }

    @Override
    public Node getNode() {
        return root;
    }

    @Override
    public void handleKey(KeyEvent event) {
        if (!standardTab.isSelected()) {
            return;
        }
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
