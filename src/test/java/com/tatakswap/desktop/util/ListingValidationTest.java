package com.tatakswap.desktop.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ListingValidationTest {
    @Test
    void acceptsValidFieldsIncludingFreeListings() {
        assertDoesNotThrow(() -> ListingValidation.validateFields(
                "Used textbook", "Books", "", 0, "Good", "Main Campus", "Clean pages and no missing chapters."));
    }

    @Test
    void rejectsTitlesOutsideWebsiteLengthBounds() {
        assertThrows(IllegalArgumentException.class, () -> ListingValidation.validateFields(
                "No", "Books", "", 100, "Good", "Main Campus", "Clean pages and no missing chapters."));
    }

    @Test
    void rejectsNegativeOrNonFinitePrices() {
        assertThrows(IllegalArgumentException.class, () -> ListingValidation.validateFields(
                "Used textbook", "Books", "", -1, "Good", "Main Campus", "Clean pages and no missing chapters."));
        assertThrows(IllegalArgumentException.class, () -> ListingValidation.validateFields(
                "Used textbook", "Books", "", Double.NaN, "Good", "Main Campus", "Clean pages and no missing chapters."));
    }

    @Test
    void rejectsInvalidCategoriesAndDescriptions() {
        assertThrows(IllegalArgumentException.class, () -> ListingValidation.validateFields(
                "Used textbook", "Furniture", "", 100, "Good", "Main Campus", "Clean pages and no missing chapters."));
        assertThrows(IllegalArgumentException.class, () -> ListingValidation.validateFields(
                "Used textbook", "Books", "", 100, "Good", "Main Campus", "Short"));
    }
}
