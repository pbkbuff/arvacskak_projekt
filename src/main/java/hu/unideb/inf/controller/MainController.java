package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.util.Duration;

public class MainController {
    private Database database;

    @FXML
    private TabPane mainTabPane;
    @FXML
    private UserController userController;
    @FXML
    private FoodController foodController;
    @FXML
    private LogController logController;
    @FXML
    private Tab logTab;

    @FXML
    private void initialize() {
        mainTabPane.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            if (oldIdx == null || newIdx == null) return;
            Tab selectedTab = mainTabPane.getTabs().get(newIdx.intValue());
            Node content = selectedTab.getContent();
            if (content == null) return;

            // Irányhelyes, finom 14 px-es becsúszás
            double offset = newIdx.intValue() > oldIdx.intValue() ? 14.0 : -14.0;
            content.setTranslateX(offset);

            TranslateTransition slide = new TranslateTransition(Duration.millis(140), content);
            slide.setFromX(offset);
            slide.setToX(0.0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            slide.play();
        });
    }

    public void setDatabase(Database database) {
        this.database = database;
        userController.setDatabase(database);
        foodController.setDatabase(database);
        logController.setDatabase(database);

        logTab.selectedProperty().addListener((obs, oldValue, selected) -> {
            if (selected) {
                logController.refresh();
            }
        });
    }
}
