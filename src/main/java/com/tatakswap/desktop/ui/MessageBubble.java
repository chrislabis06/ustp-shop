package com.tatakswap.desktop.ui;

import com.tatakswap.desktop.model.ChatMessage;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableNumberValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.ZoneId;

final class MessageBubble {
    private MessageBubble() {
    }

    static Node create(ChatMessage message, String currentUserId, ObservableNumberValue availableWidth) {
        boolean own = message.senderId().equals(currentUserId);
        Label body = new Label(message.body());
        body.setWrapText(true);
        body.setMaxWidth(Double.MAX_VALUE);
        body.getStyleClass().addAll("message-text", own ? "message-text-own" : "message-text-other");
        Label timestamp = new Label(MessagePresentation.messageTime(message.createdAt(), ZoneId.systemDefault()));
        timestamp.getStyleClass().addAll("message-time", own ? "message-time-own" : "message-time-other");
        VBox bubble = new VBox(5, body, timestamp);
        bubble.getStyleClass().addAll("message-bubble", own ? "message-own" : "message-other");
        bubble.setMaxWidth(620);
        bubble.maxWidthProperty().bind(Bindings.multiply(availableWidth, .65));
        HBox row = new HBox(bubble);
        row.setMaxWidth(Double.MAX_VALUE);
        row.setAlignment(own ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.getStyleClass().add(own ? "message-row-own" : "message-row-other");
        return row;
    }
}
