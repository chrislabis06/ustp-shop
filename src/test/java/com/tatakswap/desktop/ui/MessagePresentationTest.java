package com.tatakswap.desktop.ui;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessagePresentationTest {
    private static final ZoneId ZONE = ZoneId.of("America/Los_Angeles");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZONE);

    @Test
    void formatsInboxTimestampsAsFriendlyLocalDates() {
        assertEquals("4:00 AM", MessagePresentation.inboxTimestamp("2026-11-30T12:00:00Z", CLOCK));
        assertEquals("Yesterday", MessagePresentation.inboxTimestamp("2026-11-29T12:00:00Z", CLOCK));
        assertEquals("Nov 28", MessagePresentation.inboxTimestamp("2026-11-28T12:00:00Z", CLOCK));
        assertEquals("", MessagePresentation.inboxTimestamp("not-a-date", CLOCK));
    }

    @Test
    void formatsChatTimestampsAndDaySeparators() {
        assertEquals("4:00 AM", MessagePresentation.messageTime("2026-11-30T12:00:00Z", ZONE));
        assertEquals("Today", MessagePresentation.dayLabel("2026-11-30T12:00:00Z", CLOCK));
        assertEquals("Yesterday", MessagePresentation.dayLabel("2026-11-29T12:00:00Z", CLOCK));
        assertEquals("Nov 28", MessagePresentation.dayLabel("2026-11-28T12:00:00Z", CLOCK));
    }

    @Test
    void selectsBuyerAndSellerLabelsFromCurrentUsersRole() {
        assertEquals("buyer", MessagePresentation.participantNoun(true));
        assertEquals("Block buyer", MessagePresentation.blockButtonLabel(true));
        assertEquals("Unblock buyer", MessagePresentation.unblockButtonLabel(true));
        assertEquals("Buyer has blocked you", MessagePresentation.blockedByOtherLabel(true));
        assertEquals("Report buyer", MessagePresentation.reportButtonLabel(true));
        assertEquals("Block buyer? Their listings will be hidden and messaging between you will be disabled.",
                MessagePresentation.blockConfirmation(true));

        assertEquals("seller", MessagePresentation.participantNoun(false));
        assertEquals("Block seller", MessagePresentation.blockButtonLabel(false));
        assertEquals("Unblock seller", MessagePresentation.unblockButtonLabel(false));
        assertEquals("Seller has blocked you", MessagePresentation.blockedByOtherLabel(false));
        assertEquals("Report seller", MessagePresentation.reportButtonLabel(false));
        assertEquals("Block seller? Their listings will be hidden and messaging between you will be disabled.",
                MessagePresentation.blockConfirmation(false));
    }
}
