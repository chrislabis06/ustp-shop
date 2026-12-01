package com.tatakswap.desktop.util;

import javafx.application.Platform;
import javafx.scene.control.Alert;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class GlobalErrorHandler {
    private static final Logger LOGGER = Logger.getLogger("com.tatakswap.desktop");

    private GlobalErrorHandler() { }

    public static void install() {
        try {
            Path logDirectory = Path.of(System.getProperty("user.home"), ".tatakswap", "logs");
            Files.createDirectories(logDirectory);
            FileHandler fileHandler = new FileHandler(logDirectory.resolve("application.log").toString(), true);
            fileHandler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fileHandler);
            LOGGER.setUseParentHandlers(false);
        } catch (IOException | SecurityException exception) {
            System.err.println("Could not initialize the application log: " + exception.getMessage());
        }

        Thread.UncaughtExceptionHandler handler = (thread, error) -> {
            LOGGER.log(Level.SEVERE, "Uncaught error on " + thread.getName(), error);
            Runnable notifyUser = () -> new Alert(Alert.AlertType.ERROR,
                    "Tatak Swap encountered an unexpected error. Details are saved in ~/.tatakswap/logs/application.log.")
                    .show();
            if (Platform.isFxApplicationThread()) {
                notifyUser.run();
            } else {
                Platform.runLater(notifyUser);
            }
        };
        Thread.setDefaultUncaughtExceptionHandler(handler);
        Thread.currentThread().setUncaughtExceptionHandler(handler);
    }
}
