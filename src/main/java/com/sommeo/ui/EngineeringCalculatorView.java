package com.sommeo.ui;

import com.sommeo.core.EngineeringFormatter;
import com.sommeo.core.EngineeringMath;
import com.sommeo.core.UnitConverter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EngineeringCalculatorView implements ModeView {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED_THOUSAND = BigDecimal.valueOf(100_000);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private final VBox root = new VBox(8);
    private final Label expressionLabel = new Label();
    private final Label displayLabel = new Label();

    private final ToggleGroup tabGroup = new ToggleGroup();
    private final ToggleButton unitsTab = createTab("Unités");
    private final ToggleButton electricityTab = createTab("Électricité");
    private final ToggleButton mechanicsTab = createTab("Mécanique");
    private final ToggleButton fluidsTab = createTab("Fluides");
    private final ToggleButton signalTab = createTab("Signal");
    private final StackPane toolContainer = new StackPane();

    private final UnitPanel unitPanel;
    private final OperationPanel electricityPanel;
    private final OperationPanel mechanicsPanel;
    private final OperationPanel fluidsPanel;
    private final OperationPanel signalPanel;

    public EngineeringCalculatorView() {
        root.getStyleClass().addAll("mode-view", "engineering-view");
        root.setPadding(new Insets(12));
        root.setFocusTraversable(true);

        VBox display = new VBox(3);
        display.getStyleClass().addAll("display", "engineering-display");
        display.setPadding(new Insets(8, 16, 10, 16));

        Label heading = new Label("Notation ingénieur");
        heading.getStyleClass().add("tool-heading");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        expressionLabel.getStyleClass().add("expression");
        HBox displayHeader = new HBox(8, heading, headerSpacer, expressionLabel);
        displayHeader.setAlignment(Pos.CENTER_LEFT);

        displayLabel.getStyleClass().addAll("display-value", "engineering-value");
        displayLabel.setMaxWidth(Double.MAX_VALUE);
        displayLabel.setAlignment(Pos.CENTER_RIGHT);
        display.getChildren().addAll(displayHeader, displayLabel);

        HBox tabs = new HBox(6);
        for (ToggleButton tab : new ToggleButton[] {
                unitsTab, electricityTab, mechanicsTab, fluidsTab, signalTab}) {
            HBox.setHgrow(tab, Priority.ALWAYS);
            tab.setMaxWidth(Double.MAX_VALUE);
            tabs.getChildren().add(tab);
        }

        unitPanel = new UnitPanel();
        electricityPanel = new OperationPanel(electricityOperations());
        mechanicsPanel = new OperationPanel(mechanicsOperations());
        fluidsPanel = new OperationPanel(fluidsOperations());
        signalPanel = new OperationPanel(signalOperations());

        toolContainer.getStyleClass().add("tool-container");
        toolContainer.setAlignment(Pos.TOP_CENTER);
        VBox.setVgrow(toolContainer, Priority.ALWAYS);
        toolContainer.getChildren().setAll(unitPanel);

        tabGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                if (oldToggle != null) {
                    oldToggle.setSelected(true);
                }
                return;
            }
            showTab((ToggleButton) newToggle);
        });
        unitsTab.setSelected(true);

        root.getChildren().addAll(display, tabs, toolContainer);
        showDisplay("0", "");
    }

    private ToggleButton createTab(String text) {
        ToggleButton tab = new ToggleButton(text);
        tab.setToggleGroup(tabGroup);
        tab.getStyleClass().addAll("calc-button", "compact", "function", "tool-tab");
        tab.setFocusTraversable(false);
        tab.setMaxHeight(Double.MAX_VALUE);
        return tab;
    }

    private void showTab(ToggleButton tab) {
        if (tab == unitsTab) {
            toolContainer.getChildren().setAll(unitPanel);
        } else if (tab == electricityTab) {
            toolContainer.getChildren().setAll(electricityPanel);
        } else if (tab == mechanicsTab) {
            toolContainer.getChildren().setAll(mechanicsPanel);
        } else if (tab == fluidsTab) {
            toolContainer.getChildren().setAll(fluidsPanel);
        } else if (tab == signalTab) {
            toolContainer.getChildren().setAll(signalPanel);
        }
        root.requestFocus();
    }

    private void showDisplay(String text, String expression) {
        displayLabel.setText(text);
        expressionLabel.setText(expression == null ? "" : expression);
        displayLabel.getStyleClass().remove("display-value-long");
        if (text != null && text.length() > 18) {
            displayLabel.getStyleClass().add("display-value-long");
        }
    }

    private record FieldSpec(String key, String label, String placeholder) {
    }

    @FunctionalInterface
    private interface OperationHandler {
        Outcome compute(Map<String, BigDecimal> values);
    }

    private record Operation(String label, List<FieldSpec> fields, OperationHandler handler) {
    }

    private record Outcome(
            BigDecimal value,
            String unit,
            String expression,
            String detail,
            boolean engineeringNotation) {

        private String formatted() {
            return engineeringNotation
                    ? EngineeringFormatter.format(value, unit)
                    : EngineeringFormatter.formatDecimal(value, unit);
        }
    }

    private static Outcome engineering(BigDecimal value, String unit, String expression, String detail) {
        return new Outcome(value, unit, expression, detail, true);
    }

    private static Outcome decimal(BigDecimal value, String unit, String expression, String detail) {
        return new Outcome(value, unit, expression, detail, false);
    }

    private final class UnitPanel extends VBox {

        private final ComboBox<UnitConverter.Category> categoryCombo = new ComboBox<>();
        private final TextField valueField = new TextField();
        private final ComboBox<UnitConverter.Unit> fromCombo = new ComboBox<>();
        private final ComboBox<UnitConverter.Unit> toCombo = new ComboBox<>();
        private final Label resultLabel = new Label();
        private final Label detailLabel = new Label();

        private UnitPanel() {
            getStyleClass().add("tool-panel");
            setPadding(new Insets(4, 2, 2, 2));
            setSpacing(8);

            categoryCombo.getStyleClass().add("tool-field");
            categoryCombo.getItems().setAll(UnitConverter.categories());
            categoryCombo.setMaxWidth(Double.MAX_VALUE);
            categoryCombo.setConverter(new StringConverter<>() {
                @Override
                public String toString(UnitConverter.Category category) {
                    return category == null ? "" : category.name();
                }

                @Override
                public UnitConverter.Category fromString(String text) {
                    return null;
                }
            });
            categoryCombo.setOnAction(event -> updateUnits());

            valueField.getStyleClass().add("tool-field");
            valueField.setText("1");
            valueField.setPromptText("ex. 12,5");

            unitCombo(fromCombo);
            unitCombo(toCombo);

            GridPane form = createForm();
            addFormRow(form, 0, "Catégorie", categoryCombo);
            addFormRow(form, 1, "Valeur", valueField);
            addFormRow(form, 2, "De", fromCombo);
            addFormRow(form, 3, "Vers", toCombo);

            Button convertButton = createActionButton("Convertir", false, this::convert);
            Button swapButton = createActionButton("Inverser", true, this::swapUnits);
            HBox actions = new HBox(8, convertButton, swapButton);
            HBox.setHgrow(convertButton, Priority.ALWAYS);
            HBox.setHgrow(swapButton, Priority.ALWAYS);

            configureResultLabel(resultLabel);
            configureDetailLabel(detailLabel);

            getChildren().addAll(createHeading("Conversion d'unités"), form, actions, resultLabel, detailLabel);
            categoryCombo.setValue(UnitConverter.categories().get(0));
            updateUnits();
        }

        private void unitCombo(ComboBox<UnitConverter.Unit> combo) {
            combo.getStyleClass().add("tool-field");
            combo.setMaxWidth(Double.MAX_VALUE);
            combo.setConverter(new StringConverter<>() {
                @Override
                public String toString(UnitConverter.Unit unit) {
                    return unit == null ? "" : unit.symbol() + " — " + unit.name();
                }

                @Override
                public UnitConverter.Unit fromString(String text) {
                    return null;
                }
            });
        }

        private void updateUnits() {
            UnitConverter.Category category = categoryCombo.getValue();
            if (category == null || category.units().isEmpty()) {
                return;
            }
            List<UnitConverter.Unit> units = category.units();
            fromCombo.getItems().setAll(units);
            toCombo.getItems().setAll(units);
            fromCombo.setValue(units.get(0));
            toCombo.setValue(units.size() > 1 ? units.get(1) : units.get(0));
            resultLabel.setText("");
            detailLabel.setText("");
        }

        private void swapUnits() {
            UnitConverter.Unit from = fromCombo.getValue();
            UnitConverter.Unit to = toCombo.getValue();
            if (from == null || to == null) {
                return;
            }
            fromCombo.setValue(to);
            toCombo.setValue(from);
            convert();
        }

        private void convert() {
            try {
                UnitConverter.Category category = categoryCombo.getValue();
                UnitConverter.Unit from = fromCombo.getValue();
                UnitConverter.Unit to = toCombo.getValue();
                if (category == null || from == null || to == null) {
                    throw new IllegalArgumentException("Sélectionnez une catégorie et deux unités");
                }
                BigDecimal value = parseField(new FieldSpec("value", "Valeur", null), valueField);
                BigDecimal result = UnitConverter.convert(value, from, to);
                String formatted = EngineeringFormatter.formatDecimal(result, to.symbol());
                String sourceText = EngineeringFormatter.formatDecimal(value, from.symbol());
                resultLabel.setText("= " + formatted);
                detailLabel.setText(sourceText + "  →  " + formatted);
                showDisplay(formatted, from.symbol() + " → " + to.symbol());
            } catch (IllegalArgumentException exception) {
                setError(resultLabel, detailLabel, exception.getMessage());
            }
        }
    }

    private final class OperationPanel extends VBox {

        private final ComboBox<Operation> operationCombo = new ComboBox<>();
        private final GridPane form = createForm();
        private final Map<String, TextField> fields = new LinkedHashMap<>();
        private final Label resultLabel = new Label();
        private final Label detailLabel = new Label();

        private OperationPanel(List<Operation> operations) {
            getStyleClass().add("tool-panel");
            setPadding(new Insets(4, 2, 2, 2));
            setSpacing(8);

            operationCombo.getStyleClass().add("tool-field");
            operationCombo.getItems().setAll(operations);
            operationCombo.setMaxWidth(Double.MAX_VALUE);
            operationCombo.setConverter(new StringConverter<>() {
                @Override
                public String toString(Operation operation) {
                    return operation == null ? "" : operation.label();
                }

                @Override
                public Operation fromString(String text) {
                    return null;
                }
            });
            operationCombo.setOnAction(event -> rebuildForm());

            Button computeButton = createActionButton("Calculer", false, this::calculate);
            configureResultLabel(resultLabel);
            configureDetailLabel(detailLabel);

            getChildren().addAll(createHeading("Calcul"), operationCombo, form, computeButton, resultLabel, detailLabel);
            operationCombo.setValue(operations.get(0));
            rebuildForm();
        }

        private void rebuildForm() {
            form.getChildren().clear();
            fields.clear();
            Operation operation = operationCombo.getValue();
            if (operation == null) {
                return;
            }
            List<FieldSpec> specs = operation.fields();
            for (int i = 0; i < specs.size(); i++) {
                FieldSpec spec = specs.get(i);
                TextField field = new TextField();
                field.getStyleClass().add("tool-field");
                field.setMaxWidth(Double.MAX_VALUE);
                if (spec.placeholder() != null) {
                    field.setPromptText(spec.placeholder());
                }
                addFormRow(form, i, spec.label(), field);
                fields.put(spec.key(), field);
            }
            resultLabel.setText("");
            detailLabel.setText("");
        }

        private void calculate() {
            Operation operation = operationCombo.getValue();
            if (operation == null) {
                return;
            }
            try {
                Map<String, BigDecimal> values = new LinkedHashMap<>();
                for (FieldSpec spec : operation.fields()) {
                    values.put(spec.key(), parseField(spec, fields.get(spec.key())));
                }
                Outcome outcome = operation.handler().compute(values);
                String formatted = outcome.formatted();
                resultLabel.setText("= " + formatted);
                detailLabel.setText(outcome.detail() == null ? "" : outcome.detail());
                showDisplay(formatted, outcome.expression());
            } catch (IllegalArgumentException exception) {
                setError(resultLabel, detailLabel,
                        exception.getMessage() == null ? "Valeur invalide" : exception.getMessage());
            }
        }
    }

    private static List<Operation> electricityOperations() {
        return List.of(
                new Operation("Tension — U = R × I", List.of(
                        field("r", "Résistance (Ω)", "ex. 220"),
                        field("i", "Intensité (A)", "ex. 0,5")),
                        values -> engineering(EngineeringMath.voltage(values.get("i"), values.get("r")),
                                "V", "U = R × I", null)),
                new Operation("Intensité — I = U / R", List.of(
                        field("u", "Tension (V)", "ex. 230"),
                        field("r", "Résistance (Ω)", "ex. 46")),
                        values -> engineering(EngineeringMath.current(values.get("u"), values.get("r")),
                                "A", "I = U / R", null)),
                new Operation("Résistance — R = U / I", List.of(
                        field("u", "Tension (V)", "ex. 230"),
                        field("i", "Intensité (A)", "ex. 5")),
                        values -> engineering(EngineeringMath.resistance(values.get("u"), values.get("i")),
                                "Ω", "R = U / I", null)),
                new Operation("Puissance — P = U × I", List.of(
                        field("u", "Tension (V)", "ex. 230"),
                        field("i", "Intensité (A)", "ex. 5")),
                        values -> engineering(EngineeringMath.powerFromVoltageCurrent(values.get("u"), values.get("i")),
                                "W", "P = U × I", null)),
                new Operation("Puissance — P = R × I²", List.of(
                        field("r", "Résistance (Ω)", "ex. 10"),
                        field("i", "Intensité (A)", "ex. 2")),
                        values -> engineering(EngineeringMath.powerFromCurrentResistance(values.get("i"), values.get("r")),
                                "W", "P = R × I²", null)),
                new Operation("Puissance — P = U² / R", List.of(
                        field("u", "Tension (V)", "ex. 230"),
                        field("r", "Résistance (Ω)", "ex. 46")),
                        values -> engineering(EngineeringMath.powerFromVoltageResistance(values.get("u"), values.get("r")),
                                "W", "P = U² / R", null)),
                new Operation("Résistances en série", List.of(
                        field("r1", "Résistance 1 (Ω)", "ex. 100"),
                        field("r2", "Résistance 2 (Ω)", "ex. 220")),
                        values -> engineering(EngineeringMath.seriesResistance(values.get("r1"), values.get("r2")),
                                "Ω", "R = R₁ + R₂", null)),
                new Operation("Résistances en parallèle", List.of(
                        field("r1", "Résistance 1 (Ω)", "ex. 100"),
                        field("r2", "Résistance 2 (Ω)", "ex. 220")),
                        values -> engineering(EngineeringMath.parallelResistance(values.get("r1"), values.get("r2")),
                                "Ω", "R = (R₁ × R₂) / (R₁ + R₂)", null)),
                new Operation("Diviseur de tension", List.of(
                        field("ue", "Tension d'entrée (V)", "ex. 12"),
                        field("r1", "Résistance 1 (Ω)", "ex. 10"),
                        field("r2", "Résistance 2 (Ω)", "ex. 20")),
                        values -> engineering(EngineeringMath.voltageDivider(
                                        values.get("ue"), values.get("r1"), values.get("r2")),
                                "V", "U₂ = Ue × R₂ / (R₁ + R₂)", null)),
                new Operation("Énergie consommée — E = P × t", List.of(
                        field("p", "Puissance (W)", "ex. 2000"),
                        field("t", "Durée (h)", "ex. 1,5")),
                        values -> {
                            EngineeringMath.EnergyResult result = EngineeringMath.energy(values.get("p"), values.get("t"));
                            return engineering(result.joules(), "J", "E = P × t",
                                    "Soit " + EngineeringFormatter.formatDecimal(result.kilowattHours(), "kWh"));
                        }),
                new Operation("Niveau dBm → puissance W", List.of(
                        field("n", "Niveau (dBm)", "ex. 30")),
                        values -> engineering(EngineeringMath.dbmToWatts(values.get("n")),
                                "W", "P = 10^((N − 30) / 10)", null)),
                new Operation("Puissance W → niveau dBm", List.of(
                        field("p", "Puissance (W)", "ex. 1")),
                        values -> decimal(EngineeringMath.wattsToDbm(values.get("p")),
                                "dBm", "N = 30 + 10 log₁₀(P)", null)));
    }

    private static List<Operation> mechanicsOperations() {
        return List.of(
                new Operation("Poids — P = m × g", List.of(
                        field("m", "Masse (kg)", "ex. 75")),
                        values -> engineering(EngineeringMath.weight(values.get("m")),
                                "N", "P = m × g", "g = 9,80665 m/s²")),
                new Operation("Couple — C = F × r", List.of(
                        field("f", "Force (N)", "ex. 120"),
                        field("r", "Bras de levier (m)", "ex. 0,25")),
                        values -> engineering(EngineeringMath.torque(values.get("f"), values.get("r")),
                                "N·m", "C = F × r", null)),
                new Operation("Puissance — P = C × ω", List.of(
                        field("c", "Couple (N·m)", "ex. 50"),
                        field("n", "Vitesse (tr/min)", "ex. 1500")),
                        values -> engineering(EngineeringMath.mechanicalPower(values.get("c"), values.get("n")),
                                "W", "P = C × 2πN / 60", null)),
                new Operation("Rotation → vitesse linéaire", List.of(
                        field("n", "Vitesse (tr/min)", "ex. 1500"),
                        field("r", "Rayon (m)", "ex. 0,1")),
                        values -> {
                            EngineeringMath.LinearSpeedResult result =
                                    EngineeringMath.rotationToLinear(values.get("n"), values.get("r"));
                            return engineering(result.metersPerSecond(), "m/s", "v = 2πrN / 60",
                                    "Soit " + EngineeringFormatter.formatDecimal(result.kilometersPerHour(), "km/h"));
                        }),
                new Operation("Engrenage / poulie", List.of(
                        field("z1", "Grandeur menante Z₁ / D₁", "ex. 20"),
                        field("z2", "Grandeur menée Z₂ / D₂", "ex. 60"),
                        field("n1", "Vitesse d'entrée (tr/min)", "ex. 1500")),
                        values -> {
                            EngineeringMath.GearResult result =
                                    EngineeringMath.gearOutput(values.get("n1"), values.get("z1"), values.get("z2"));
                            return decimal(result.outputRpm(), "tr/min", "N₂ = N₁ × Z₁ / Z₂",
                                    "Rapport Z₂ / Z₁ = " + EngineeringFormatter.formatDecimal(result.reductionRatio(), ""));
                        }),
                new Operation("Contrainte — σ = F / S", List.of(
                        field("f", "Force (N)", "ex. 10000"),
                        field("s", "Section (mm²)", "ex. 250")),
                        values -> engineering(EngineeringMath.stress(values.get("f"), values.get("s")),
                                "Pa", "σ = F / S", "1 N/mm² = 1 MPa")));
    }

    private static List<Operation> fluidsOperations() {
        return List.of(
                new Operation("Pression hydrostatique — p = ρ × g × h", List.of(
                        field("rho", "Masse volumique (kg/m³)", "ex. 1000"),
                        field("h", "Hauteur (m)", "ex. 10")),
                        values -> {
                            BigDecimal pressure = EngineeringMath.hydrostaticPressure(values.get("rho"), values.get("h"));
                            return engineering(pressure, "Pa", "p = ρ × g × h",
                                    "Soit " + EngineeringFormatter.formatDecimal(
                                            pressure.divide(HUNDRED_THOUSAND, INTERNAL), "bar"));
                        }),
                new Operation("Débit volumique — Q = V / t", List.of(
                        field("v", "Volume (L)", "ex. 50"),
                        field("t", "Durée (s)", "ex. 10")),
                        values -> {
                            BigDecimal flow = EngineeringMath.volumetricFlow(values.get("v"), values.get("t"));
                            return engineering(flow, "L/s", "Q = V / t",
                                    "Soit " + EngineeringFormatter.formatDecimal(
                                            flow.multiply(new BigDecimal("3.6")), "m³/h"));
                        }),
                new Operation("Écoulement en conduite", List.of(
                        field("q", "Débit (L/s)", "ex. 2"),
                        field("d", "Diamètre intérieur (mm)", "ex. 40")),
                        values -> {
                            EngineeringMath.PipeFlowResult result =
                                    EngineeringMath.pipeFlow(values.get("q"), values.get("d"));
                            return engineering(result.velocityMetersPerSecond(), "m/s",
                                    "v = Q / S avec S = πD² / 4",
                                    "Section " + EngineeringFormatter.formatDecimal(result.sectionSquareMillimeters(), "mm²")
                                            + "  ·  Débit " + EngineeringFormatter.formatDecimal(
                                            result.flowCubicMetersPerHour(), "m³/h"));
                        }),
                new Operation("Masse volumique — ρ = m / V", List.of(
                        field("m", "Masse (kg)", "ex. 2,5"),
                        field("v", "Volume (L)", "ex. 2,5")),
                        values -> decimal(EngineeringMath.density(values.get("m"), values.get("v")),
                                "kg/m³", "ρ = m / V", null)));
    }

    private static List<Operation> signalOperations() {
        return List.of(
                new Operation("Période depuis fréquence — T = 1 / f", List.of(
                        field("f", "Fréquence (Hz)", "ex. 50")),
                        values -> engineering(EngineeringMath.periodFromFrequency(values.get("f")),
                                "s", "T = 1 / f", null)),
                new Operation("Fréquence depuis période — f = 1 / T", List.of(
                        field("t", "Période (s)", "ex. 0,02")),
                        values -> engineering(EngineeringMath.frequencyFromPeriod(values.get("t")),
                                "Hz", "f = 1 / T", null)),
                new Operation("Longueur d'onde — λ = c / f", List.of(
                        field("f", "Fréquence (Hz)", "ex. 100000000")),
                        values -> engineering(EngineeringMath.wavelength(values.get("f")),
                                "m", "λ = c / f", "c = 299 792 458 m/s dans le vide")),
                new Operation("Gain en puissance — G = 10 log₁₀(Ps / Pe)", List.of(
                        field("ps", "Puissance de sortie", "ex. 10"),
                        field("pe", "Puissance d'entrée", "ex. 1")),
                        values -> decimal(EngineeringMath.powerGainDb(values.get("ps"), values.get("pe")),
                                "dB", "G = 10 log₁₀(Ps / Pe)", null)),
                new Operation("Gain en tension — G = 20 log₁₀(Vs / Ve)", List.of(
                        field("vs", "Tension de sortie", "ex. 10"),
                        field("ve", "Tension d'entrée", "ex. 1")),
                        values -> decimal(EngineeringMath.voltageGainDb(values.get("vs"), values.get("ve")),
                                "dB", "G = 20 log₁₀(Vs / Ve)", null)),
                new Operation("Rapport de puissance depuis dB", List.of(
                        field("g", "Gain (dB)", "ex. 10")),
                        values -> decimal(EngineeringMath.powerRatioFromDb(values.get("g")),
                                "", "R = 10^(G / 10)", "Rapport sans unité")),
                new Operation("Rapport de tension depuis dB", List.of(
                        field("g", "Gain (dB)", "ex. 20")),
                        values -> decimal(EngineeringMath.voltageRatioFromDb(values.get("g")),
                                "", "R = 10^(G / 20)", "Rapport d'amplitude")),
                new Operation("dBm → mW", List.of(
                        field("n", "Niveau (dBm)", "ex. 30")),
                        values -> {
                            BigDecimal milliwatts = EngineeringMath.dbmToMilliwatts(values.get("n"));
                            BigDecimal watts = milliwatts.divide(THOUSAND, INTERNAL);
                            return decimal(milliwatts, "mW", "P = 10^(N / 10)",
                                    "Soit " + EngineeringFormatter.format(watts, "W"));
                        }),
                new Operation("mW → dBm", List.of(
                        field("p", "Puissance (mW)", "ex. 1000")),
                        values -> decimal(EngineeringMath.milliwattsToDbm(values.get("p")),
                                "dBm", "N = 10 log₁₀(P)", "P en milliwatts")),
                new Operation("Crête → RMS (sinus)", List.of(
                        field("v", "Tension crête (V)", "ex. 325")),
                        values -> engineering(EngineeringMath.rmsFromPeak(values.get("v")),
                                "V", "Vrms = Vcrête / √2", "Facteur de crête √2 ≈ 1,414")),
                new Operation("RMS → crête (sinus)", List.of(
                        field("v", "Tension RMS (V)", "ex. 230")),
                        values -> engineering(EngineeringMath.peakFromRms(values.get("v")),
                                "V", "Vcrête = Vrms × √2", "Facteur de crête √2 ≈ 1,414")));
    }

    private static FieldSpec field(String key, String label, String placeholder) {
        return new FieldSpec(key, label, placeholder);
    }

    private static BigDecimal parseField(FieldSpec spec, TextField field) {
        String text = field == null ? null : field.getText();
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(spec.label() + " requis");
        }
        try {
            return EngineeringFormatter.parse(text);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(spec.label() + " invalide");
        }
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
        labelColumn.setMinWidth(150);
        labelColumn.setPrefWidth(150);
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

    private static void setError(Label result, Label detail, String message) {
        result.setText("Erreur");
        detail.setText(message == null || message.isBlank() ? "Valeur invalide" : message);
    }

    @Override
    public Node getNode() {
        return root;
    }
}
