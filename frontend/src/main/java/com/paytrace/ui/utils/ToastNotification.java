package com.paytrace.ui.utils;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Non-blocking toast popup that fades in, holds, and fades out.
 * Stacks bottom-right, like Slack/Discord notifications.
 *
 * Usage:
 *   ToastNotification.show(stage, "✓ Quote sent successfully", ToastType.SUCCESS);
 */
public class ToastNotification {

    public enum ToastType {
        SUCCESS("#16a34a", "#dcfce7"),
        ERROR  ("#dc2626", "#fee2e2"),
        WARNING("#d97706", "#fef3c7"),
        INFO   ("#2563eb", "#dbeafe");

        public final String borderColor;
        public final String bgColor;

        ToastType(String borderColor, String bgColor) {
            this.borderColor = borderColor;
            this.bgColor     = bgColor;
        }
    }

    public static void show(Window window, String message) {
        show(window, message, ToastType.INFO);
    }

    public static void show(Window window, String message, ToastType type) {
        if (window == null || window.getScene() == null) return;
        StackPane root = (StackPane) findRootStackPane(window);
        if (root == null) return;

        Label toast = new Label(message);
        toast.setStyle(
                "-fx-background-color: " + type.bgColor + ";" +
                        "-fx-text-fill: " + type.borderColor + ";" +
                        "-fx-padding: 14 22;" +
                        "-fx-background-radius: 10;" +
                        "-fx-border-radius: 10;" +
                        "-fx-border-color: " + type.borderColor + ";" +
                        "-fx-border-width: 1.5;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: 600;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 4);"
        );
        toast.setOpacity(0);
        StackPane.setAlignment(toast, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toast, new javafx.geometry.Insets(0, 24, 32, 0));
        root.getChildren().add(toast);

        FadeTransition fadeIn  = new FadeTransition(Duration.millis(220), toast);
        fadeIn.setFromValue(0); fadeIn.setToValue(1);

        PauseTransition hold = new PauseTransition(Duration.millis(2400));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(280), toast);
        fadeOut.setFromValue(1); fadeOut.setToValue(0);

        SequentialTransition seq = new SequentialTransition(fadeIn, hold, fadeOut);
        seq.setOnFinished(e -> root.getChildren().remove(toast));
        seq.play();
    }

    private static StackPane findRootStackPane(Window window) {
        if (window.getScene() == null) return null;
        var root = window.getScene().getRoot();
        if (root instanceof StackPane) return (StackPane) root;
        // Wrap the existing root in a StackPane so toasts have somewhere to land
        StackPane wrapper = new StackPane(root);
        window.getScene().setRoot(wrapper);
        return wrapper;
    }
}