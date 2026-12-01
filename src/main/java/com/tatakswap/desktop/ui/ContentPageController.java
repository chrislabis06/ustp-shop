package com.tatakswap.desktop.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Shared FXML layout for the desktop application's content screens. */
public final class ContentPageController {
    @FXML private VBox root;
    @FXML private Label eyebrow;
    @FXML private Label heading;
    @FXML private Label subtitle;

    public VBox configure(String eyebrowText,String headingText,String subtitleText){
        eyebrow.setText(eyebrowText.toUpperCase(java.util.Locale.ROOT));
        heading.setText(headingText);
        subtitle.setText(subtitleText);
        return root;
    }
}
