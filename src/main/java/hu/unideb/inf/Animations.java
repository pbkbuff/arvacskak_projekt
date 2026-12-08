package hu.unideb.inf;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.util.Duration;

public final class Animations {

    private Animations() {
    }

    // a nem lathato fulek tartalmat is bejarja
    public static void install(Node node) {
        if (node instanceof Button button) {
            animateButton(button);
        } else if (node instanceof Label label && "totalLabel".equals(label.getId())) {
            pulseOnChange(label);
        } else if (node instanceof TabPane tabs) {
            tabs.getTabs().forEach(tab -> install(tab.getContent()));
            tabs.getSelectionModel().selectedItemProperty()
                    .addListener((obs, oldTab, tab) -> slideIn(tab.getContent()));
        } else if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(Animations::install);
        }
    }

    public static void slideIn(Node node) {
        FadeTransition fade = new FadeTransition(Duration.millis(280), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition move = new TranslateTransition(Duration.millis(280), node);
        move.setFromY(16);
        move.setToY(0);
        new ParallelTransition(fade, move).play();
    }

    // rairasra megno, kattintasra benyomodik
    private static void animateButton(Button button) {
        ScaleTransition scale = new ScaleTransition(Duration.millis(120), button);
        Runnable update = () -> {
            double size = button.isPressed() ? 0.95 : button.isHover() ? 1.03 : 1;
            scale.stop();
            scale.setToX(size);
            scale.setToY(size);
            scale.playFromStart();
        };
        button.hoverProperty().addListener((obs, oldValue, newValue) -> update.run());
        button.pressedProperty().addListener((obs, oldValue, newValue) -> update.run());
    }

    private static void pulseOnChange(Label label) {
        FadeTransition fade = new FadeTransition(Duration.millis(450), label);
        fade.setFromValue(0.2);
        fade.setToValue(1);
        label.textProperty().addListener((obs, oldValue, newValue) -> fade.playFromStart());
    }
}
