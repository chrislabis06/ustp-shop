package com.tatakswap.desktop;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.text.Font;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import com.tatakswap.desktop.ui.TatakSwapController;
import com.tatakswap.desktop.util.AppConfig;
import com.tatakswap.desktop.util.GlobalErrorHandler;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class TatakSwapApplication extends Application {
    @Override public void start(Stage stage) throws Exception {
        GlobalErrorHandler.install();
        loadBundledFont("/fonts/Inter-Regular.ttf", 14);
        loadBundledFont("/fonts/Inter-SemiBold.ttf", 14);
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        javafx.scene.Parent root;
        try {
            root = loader.load();
        } catch (Exception error) {
            String configurationHelp = AppConfig.startupConfigurationHelp(error);
            if (configurationHelp == null) throw error;
            Alert alert = new Alert(Alert.AlertType.ERROR, configurationHelp);
            alert.setTitle("Configuration error");
            alert.setHeaderText("Supabase URL configuration is invalid");
            alert.showAndWait();
            Platform.exit();
            return;
        }
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double requestedWidth = Double.parseDouble(System.getProperty("tatakswap.snapshot.width", "1100"));
        double requestedHeight = Double.parseDouble(System.getProperty("tatakswap.snapshot.height", "700"));
        double windowWidth = Math.min(Math.max(900, requestedWidth), bounds.getWidth());
        double windowHeight = Math.min(Math.max(600, requestedHeight), bounds.getHeight());
        Scene scene = new Scene(root, windowWidth, windowHeight);
        ((TatakSwapController) loader.getController()).installNavigation(scene);
        scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        stage.setTitle("Tatak Swap | USTP Campus Marketplace");
        var appIcon = getClass().getResource("/images/ts-monogram.png");
        if (appIcon != null) stage.getIcons().add(new Image(appIcon.toExternalForm()));
        stage.setResizable(true);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setMaxWidth(bounds.getWidth());
        stage.setMaxHeight(bounds.getHeight());
        stage.setScene(scene);
        stage.show();
        stage.setMaximized(false);
        stage.centerOnScreen();
        scene.widthProperty().addListener((observable, oldWidth, newWidth) -> updateBreakpoint(scene, newWidth.doubleValue()));
        updateBreakpoint(scene, windowWidth);
        String snapshotPath = System.getProperty("tatakswap.snapshot");
        if (snapshotPath != null && !snapshotPath.isBlank()) {
            Platform.runLater(() -> {
                try {
                    Path output = Path.of(snapshotPath).toAbsolutePath();
                    Path parent = output.getParent();
                    if (parent != null) Files.createDirectories(parent);

                    scene.getRoot().applyCss();
                    scene.getRoot().layout();
                    WritableImage snapshot = scene.getRoot().snapshot(null, null);
                    int width = (int) snapshot.getWidth();
                    int height = (int) snapshot.getHeight();
                    int[] pixels = new int[width * height];
                    PixelReader reader = snapshot.getPixelReader();
                    reader.getPixels(0, 0, width, height,
                            javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, width);

                    BufferedImage png = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                    png.setRGB(0, 0, width, height, pixels, 0, width);
                    if (!ImageIO.write(png, "png", output.toFile())) {
                        throw new IOException("No PNG writer is available.");
                    }
                    Platform.exit();
                } catch (IOException | RuntimeException ex) {
                    System.getLogger(TatakSwapApplication.class.getName()).log(
                            System.Logger.Level.ERROR,
                            "Could not write JavaFX snapshot to " + snapshotPath,
                            ex);
                    Platform.exit();
                }
            });
        }
    }
    private static void loadBundledFont(String resource, double size) {
        var url = TatakSwapApplication.class.getResource(resource);
        if (url != null) Font.loadFont(url.toExternalForm(), size);
    }

    private static void updateBreakpoint(Scene scene, double width) {
        var root = scene.getRoot();
        root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("compact"), width < 1024);
        root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("medium"), width >= 1024 && width <= 1280);
        root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("wide"), width > 1280);
    }
    public static void main(String[] args) { launch(args); }
}
