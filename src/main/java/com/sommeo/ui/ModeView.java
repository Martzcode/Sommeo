package com.sommeo.ui;

import javafx.scene.Node;
import javafx.scene.input.KeyEvent;

public interface ModeView {

    Node getNode();

    default void handleKey(KeyEvent event) {
    }
}
