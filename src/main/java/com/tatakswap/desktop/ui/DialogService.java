package com.tatakswap.desktop.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.TextInputDialog;

import java.util.List;
import java.util.Optional;

public final class DialogService {
    enum Purpose {
        ERROR,
        WARNING,
        INFORMATION,
        CONFIRMATION
    }

    public void error(String title, String message) {
        show(Purpose.ERROR, title, message);
    }

    public void warning(String title, String message) {
        show(Purpose.WARNING, title, message);
    }

    public void information(String title, String message) {
        show(Purpose.INFORMATION, title, message);
    }

    public boolean confirm(String title, String message) {
        Alert alert = createAlert(Purpose.CONFIRMATION, title, message);
        alert.getButtonTypes().setAll(ButtonType.CANCEL, ButtonType.OK);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    public boolean confirm(String message) {
        return confirm(null, message);
    }

    public Optional<String> choose(String title, String header, String content,
                                   String defaultChoice, List<String> choices) {
        ChoiceDialog<String> dialog = new ChoiceDialog<>(defaultChoice, choices);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText(content);
        return dialog.showAndWait();
    }

    public Optional<String> requestText(String title, String header) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        return dialog.showAndWait();
    }

    private void show(Purpose purpose, String title, String message) {
        createAlert(purpose, title, message).showAndWait();
    }

    private Alert createAlert(Purpose purpose, String title, String message) {
        Alert alert = new Alert(alertTypeFor(purpose), message, ButtonType.OK);
        if (title != null) {
            alert.setTitle(title);
        }
        return alert;
    }

    static Alert.AlertType alertTypeFor(Purpose purpose) {
        return switch (purpose) {
            case ERROR -> Alert.AlertType.ERROR;
            case WARNING -> Alert.AlertType.WARNING;
            case INFORMATION -> Alert.AlertType.INFORMATION;
            case CONFIRMATION -> Alert.AlertType.CONFIRMATION;
        };
    }
}
