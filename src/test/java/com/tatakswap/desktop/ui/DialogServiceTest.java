package com.tatakswap.desktop.ui;

import javafx.scene.control.Alert;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DialogServiceTest {
    @Test
    void selectsAlertTypeByDialogPurpose() {
        assertEquals(Alert.AlertType.ERROR, DialogService.alertTypeFor(DialogService.Purpose.ERROR));
        assertEquals(Alert.AlertType.WARNING, DialogService.alertTypeFor(DialogService.Purpose.WARNING));
        assertEquals(Alert.AlertType.INFORMATION, DialogService.alertTypeFor(DialogService.Purpose.INFORMATION));
        assertEquals(Alert.AlertType.CONFIRMATION, DialogService.alertTypeFor(DialogService.Purpose.CONFIRMATION));
    }
}
