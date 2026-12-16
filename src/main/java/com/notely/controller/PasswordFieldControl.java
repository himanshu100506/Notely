package com.notely.controller;

import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.beans.property.StringProperty;

/** Password input with an accessible show/hide control. */
final class PasswordFieldControl extends StackPane {
    private final PasswordField hiddenField = new PasswordField();
    private final TextField visibleField = new TextField();
    private final Button toggle = new Button("Show");

    PasswordFieldControl(String prompt) {
        getStyleClass().add("auth-password-control");
        hiddenField.setPromptText(prompt);
        visibleField.setPromptText(prompt);
        hiddenField.getStyleClass().add("auth-input");
        visibleField.getStyleClass().add("auth-input");
        visibleField.setManaged(false);
        visibleField.setVisible(false);
        visibleField.textProperty().bindBidirectional(hiddenField.textProperty());

        toggle.getStyleClass().add("password-toggle");
        toggle.setFocusTraversable(false);
        toggle.setTooltip(new Tooltip("Show password"));
        toggle.setOnAction(event -> toggleVisibility());
        StackPane.setAlignment(toggle, javafx.geometry.Pos.CENTER_RIGHT);
        getChildren().addAll(hiddenField, visibleField, toggle);
    }

    private void toggleVisibility() {
        boolean show = !visibleField.isVisible();
        visibleField.setVisible(show);
        visibleField.setManaged(show);
        hiddenField.setVisible(!show);
        hiddenField.setManaged(!show);
        toggle.setText(show ? "Hide" : "Show");
        toggle.setTooltip(new Tooltip(show ? "Hide password" : "Show password"));
        if (show) { visibleField.requestFocus(); visibleField.positionCaret(visibleField.getLength()); }
        else { hiddenField.requestFocus(); hiddenField.positionCaret(hiddenField.getLength()); }
    }

    String getText() { return hiddenField.getText(); }
    StringProperty textProperty() { return hiddenField.textProperty(); }
    void clear() { hiddenField.clear(); }
    void setOnAction(Runnable action) {
        hiddenField.setOnAction(event -> action.run());
        visibleField.setOnAction(event -> action.run());
    }
    void setInputsDisabled(boolean value) { hiddenField.setDisable(value); visibleField.setDisable(value); toggle.setDisable(value); }
}
