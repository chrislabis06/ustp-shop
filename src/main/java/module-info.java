module com.tatakswap.desktop {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.swing;
    requires java.net.http;
    requires java.prefs;
    requires java.desktop;
    requires java.logging;
    requires com.fasterxml.jackson.databind;
    opens com.tatakswap.desktop.ui to javafx.fxml;
    opens com.tatakswap.desktop.model to com.fasterxml.jackson.databind;
    exports com.tatakswap.desktop;
    exports com.tatakswap.desktop.ui;
    exports com.tatakswap.desktop.service;
    exports com.tatakswap.desktop.model;
    exports com.tatakswap.desktop.util;
}
