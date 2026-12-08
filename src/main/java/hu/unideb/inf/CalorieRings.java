package hu.unideb.inf;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

// negy gyuru kivulrol befele: kaloria, feherje, zsir, szenhidrat
public class CalorieRings extends VBox {

    private static final double SIZE = 200;
    private static final double WIDTH = 11;
    private static final String[] NAMES = {"Kalória", "Fehérje", "Zsír", "Szénhidrát"};
    private static final String[] COLORS = {"#2fd158", "#ff9500", "#2196f3", "#e91e63"};

    private final List<Arc> arcs = new ArrayList<>();
    private final Label number = new Label("–");
    private final Label unit = new Label();
    private final Label caption = new Label();
    private final DoubleProperty remaining = new SimpleDoubleProperty();
    private Timeline timeline;
    private boolean hasTarget;

    public CalorieRings() {
        super(8);
        setAlignment(Pos.CENTER);

        Pane rings = new Pane();
        rings.setMinSize(SIZE, SIZE);
        rings.setMaxSize(SIZE, SIZE);
        HBox legend = new HBox(10);
        legend.setAlignment(Pos.CENTER);

        for (int i = 0; i < NAMES.length; i++) {
            Color color = Color.web(COLORS[i]);
            double radius = (SIZE - WIDTH) / 2 - i * (WIDTH + 3);

            Circle track = new Circle(SIZE / 2, SIZE / 2, radius, Color.TRANSPARENT);
            track.setStroke(color.deriveColor(0, 1, 1, 0.18));
            track.setStrokeWidth(WIDTH);

            Arc arc = new Arc(SIZE / 2, SIZE / 2, radius, radius, 90, 0);
            arc.setFill(Color.TRANSPARENT);
            arc.setStroke(color);
            arc.setStrokeWidth(WIDTH);
            arc.setStrokeLineCap(StrokeLineCap.ROUND);
            // nulla hossznal ne latsszon potty
            arc.visibleProperty().bind(arc.lengthProperty().lessThan(0));

            rings.getChildren().addAll(track, arc);
            arcs.add(arc);

            Label name = new Label(NAMES[i], new Circle(5, color));
            legend.getChildren().add(name);
        }

        number.getStyleClass().add("ring-number");
        remaining.addListener((obs, oldValue, value) -> {
            if (hasTarget) {
                number.setText(String.valueOf(Math.round(Math.abs(value.doubleValue()))));
            }
        });
        unit.getStyleClass().add("ring-caption");
        caption.getStyleClass().add("ring-caption");
        VBox center = new VBox(-2, unit, number, caption);
        center.setAlignment(Pos.CENTER);

        StackPane stack = new StackPane(rings, center);
        stack.setMaxWidth(SIZE);
        getChildren().addAll(stack, legend);
    }

    // eaten es target sorrendje: kaloria, feherje, zsir, szenhidrat. 0 cel = nincs felhasznalo
    public void show(double[] eaten, double[] target) {
        if (timeline != null) {
            timeline.stop();
        }
        hasTarget = target[0] > 0;
        double left = hasTarget ? target[0] - eaten[0] : 0;
        boolean over = Math.round(left) < 0;

        unit.setText(hasTarget ? "kcal" : "");
        caption.setText(!hasTarget ? "" : over ? "túllépve" : "maradt");
        number.setStyle(over ? "-fx-text-fill: -piros;" : "");

        List<KeyValue> values = new ArrayList<>();
        for (int i = 0; i < arcs.size(); i++) {
            double part = target[i] > 0 ? Math.min(1, eaten[i] / target[i]) : 0;
            // negativ hossz = oramutato jarasaval egyezo irany
            values.add(new KeyValue(arcs.get(i).lengthProperty(), -360 * part, Interpolator.EASE_BOTH));
        }
        values.add(new KeyValue(remaining, left, Interpolator.EASE_BOTH));

        if (!hasTarget) {
            number.setText("–");
        } else {
            number.setText(String.valueOf(Math.round(Math.abs(remaining.get()))));
        }
        timeline = new Timeline(new KeyFrame(Duration.millis(900), values.toArray(KeyValue[]::new)));
        timeline.play();
    }
}
