package com.tatakswap.desktop.util;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;

import java.util.ArrayDeque;
import java.util.Deque;

public final class NavigationService {
    private final StackPane host;
    private final Deque<Node> history = new ArrayDeque<>();
    private Runnable beforeBack = () -> {};

    public NavigationService(StackPane host) {
        this.host = host;
    }

    public void navigate(Node screen) {
        if (!host.getChildren().isEmpty()) {
            Node current = host.getChildren().getFirst();
            if (current == screen) {
                return;
            }
            history.push(current);
        }
        host.getChildren().setAll(screen);
    }

    public boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        beforeBack.run();
        host.getChildren().setAll(history.pop());
        return true;
    }

    public void setBeforeBack(Runnable action) { beforeBack = action == null ? () -> {} : action; }

    public void install(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            boolean backShortcut = event.getCode() == KeyCode.LEFT
                    && (event.isAltDown() || event.isMetaDown());
            if (backShortcut && back()) {
                event.consume();
            }
        });
    }
}
