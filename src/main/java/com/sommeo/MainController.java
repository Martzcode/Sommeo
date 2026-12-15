package com.sommeo;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class MainController {

    @FXML
    private Label statusLabel;

    @FXML
    private void initialize() {
        statusLabel.setText("Prêt");
    }

    @FXML
    private void onAction() {
        statusLabel.setText("Bouton cliqué !");
    }
}
