package com.sommeo.ui;

import com.sommeo.core.CalculatorMode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class PlaceholderView implements ModeView {

    private final VBox root = new VBox(12);

    public PlaceholderView(CalculatorMode mode) {
        root.getStyleClass().add("mode-view");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(32));

        Label symbol = new Label(mode.getSymbol());
        symbol.getStyleClass().add("placeholder-symbol");

        Label title = new Label(mode.getLabel());
        title.getStyleClass().add("placeholder-title");

        Label description = new Label(mode.getDescription());
        description.getStyleClass().add("placeholder-description");

        Label badge = new Label("Bientôt disponible");
        badge.getStyleClass().add("placeholder-badge");

        root.getChildren().addAll(symbol, title, description, badge);
    }

    @Override
    public Node getNode() {
        return root;
    }
}
