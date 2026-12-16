package com.sommeo;

import com.sommeo.core.CalculatorMode;
import com.sommeo.ui.EngineeringCalculatorView;
import com.sommeo.ui.GraphingCalculatorView;
import com.sommeo.ui.ModeView;
import com.sommeo.ui.MonetaryCalculatorView;
import com.sommeo.ui.NormalCalculatorView;
import com.sommeo.ui.PlaceholderView;
import com.sommeo.ui.ScientificCalculatorView;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;

public class MainController {

    @FXML
    private BorderPane root;

    @FXML
    private HBox titleBar;

    @FXML
    private MenuButton modeSelector;

    @FXML
    private ToggleButton pinButton;

    @FXML
    private Button minimizeButton;

    @FXML
    private Button closeButton;

    @FXML
    private StackPane contentArea;

    private final Map<CalculatorMode, ModeView> views = new EnumMap<>(CalculatorMode.class);
    private ModeView activeView;
    private double dragOffsetX;
    private double dragOffsetY;

    @FXML
    private void initialize() {
        populateModeSelector();
        setupWindowControls();
        setupWindowDrag();

        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
            }
        });

        showMode(CalculatorMode.NORMAL);
    }

    private void populateModeSelector() {
        modeSelector.setFocusTraversable(false);
        boolean professionalSeparatorAdded = false;
        for (CalculatorMode mode : CalculatorMode.values()) {
            if (mode.isProfessional() && !professionalSeparatorAdded) {
                modeSelector.getItems().add(new SeparatorMenuItem());
                professionalSeparatorAdded = true;
            }
            MenuItem item = new MenuItem(mode.getLabel());
            item.setOnAction(event -> showMode(mode));
            modeSelector.getItems().add(item);
        }
    }

    private void setupWindowControls() {
        pinButton.setFocusTraversable(false);
        pinButton.setTooltip(new Tooltip("Rester au premier plan"));
        pinButton.selectedProperty().addListener(
                (observable, oldValue, selected) -> getStage().setAlwaysOnTop(selected));
        minimizeButton.setFocusTraversable(false);
        closeButton.setFocusTraversable(false);

        minimizeButton.setOnAction(event -> getStage().setIconified(true));
        closeButton.setOnAction(event -> getStage().close());
    }

    private void setupWindowDrag() {
        titleBar.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            dragOffsetX = event.getScreenX() - getStage().getX();
            dragOffsetY = event.getScreenY() - getStage().getY();
        });

        titleBar.setOnMouseDragged(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            Stage stage = getStage();
            stage.setX(event.getScreenX() - dragOffsetX);
            stage.setY(event.getScreenY() - dragOffsetY);
        });
    }

    private Stage getStage() {
        return (Stage) root.getScene().getWindow();
    }

    private void showMode(CalculatorMode mode) {
        ModeView view = views.computeIfAbsent(mode, this::createView);
        activeView = view;
        modeSelector.setText(mode.getLabel());
        modeSelector.setTooltip(new Tooltip(mode.getDescription()));
        resizeWindow(mode);
        Node node = view.getNode();
        contentArea.getChildren().setAll(node);
        node.requestFocus();
    }

    private ModeView createView(CalculatorMode mode) {
        if (mode == CalculatorMode.NORMAL) {
            return new NormalCalculatorView();
        }
        if (mode == CalculatorMode.MONETARY) {
            return new MonetaryCalculatorView();
        }
        if (mode == CalculatorMode.SCIENTIFIC) {
            return new ScientificCalculatorView();
        }
        if (mode == CalculatorMode.GRAPHING) {
            return new GraphingCalculatorView();
        }
        if (mode == CalculatorMode.ENGINEERING) {
            return new EngineeringCalculatorView();
        }
        return new PlaceholderView(mode);
    }

    private void resizeWindow(CalculatorMode mode) {
        if (root.getScene() == null || !(root.getScene().getWindow() instanceof Stage stage) || !stage.isShowing()) {
            return;
        }
        boolean scientific = mode == CalculatorMode.SCIENTIFIC;
        boolean monetary = mode == CalculatorMode.MONETARY;
        boolean graphing = mode == CalculatorMode.GRAPHING;
        boolean engineering = mode == CalculatorMode.ENGINEERING;
        double width = graphing ? 680 : (scientific || engineering) ? 540 : monetary ? 460 : 400;
        double height = graphing || scientific || engineering ? 720 : monetary ? 680 : 600;
        if (Math.abs(stage.getWidth() - width) < 0.5 && Math.abs(stage.getHeight() - height) < 0.5) {
            return;
        }
        double centerX = stage.getX() + stage.getWidth() / 2;
        double centerY = stage.getY() + stage.getHeight() / 2;
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setX(centerX - width / 2);
        stage.setY(centerY - height / 2);
    }

    private void handleKeyPressed(KeyEvent event) {
        if (activeView != null) {
            activeView.handleKey(event);
        }
    }
}
