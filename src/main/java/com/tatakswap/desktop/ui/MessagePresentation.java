package com.tatakswap.desktop.ui;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

final class MessagePresentation {
    private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ROOT);
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ROOT);

    private MessagePresentation() { }

    static String inboxTimestamp(String timestamp, Clock clock) {
        Instant instant = parse(timestamp);
        if (instant == null) return "";
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        LocalDate today = LocalDate.now(clock);
        if (date.equals(today)) return CLOCK_TIME.withZone(clock.getZone()).format(instant);
        if (date.equals(today.minusDays(1))) return "Yesterday";
        return MONTH_DAY.withZone(clock.getZone()).format(instant);
    }

    static String messageTime(String timestamp, ZoneId zone) {
        Instant instant = parse(timestamp);
        return instant == null ? "" : CLOCK_TIME.withZone(zone).format(instant);
    }

    static String dayLabel(String timestamp, Clock clock) {
        Instant instant = parse(timestamp);
        if (instant == null) return "";
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        LocalDate today = LocalDate.now(clock);
        if (date.equals(today)) return "Today";
        if (date.equals(today.minusDays(1))) return "Yesterday";
        return MONTH_DAY.withZone(clock.getZone()).format(instant);
    }

    static String participantNoun(boolean currentUserIsSeller) {
        return currentUserIsSeller ? "buyer" : "seller";
    }

    static String blockButtonLabel(boolean currentUserIsSeller) {
        return "Block " + participantNoun(currentUserIsSeller);
    }

    static String unblockButtonLabel(boolean currentUserIsSeller) {
        return "Unblock " + participantNoun(currentUserIsSeller);
    }

    static String blockedByOtherLabel(boolean currentUserIsSeller) {
        return capitalize(participantNoun(currentUserIsSeller)) + " has blocked you";
    }

    static String reportButtonLabel(boolean currentUserIsSeller) {
        return "Report " + participantNoun(currentUserIsSeller);
    }

    static String blockConfirmation(boolean currentUserIsSeller) {
        return "Block " + participantNoun(currentUserIsSeller)
                + "? Their listings will be hidden and messaging between you will be disabled.";
    }

    private static String capitalize(String value) {
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }

    private static Instant parse(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) return null;
        try {
            return Instant.parse(timestamp);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
