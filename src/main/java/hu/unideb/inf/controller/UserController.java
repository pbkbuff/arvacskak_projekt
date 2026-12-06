package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import hu.unideb.inf.model.ActivityLevel;
import hu.unideb.inf.model.Goal;
import hu.unideb.inf.model.Sex;
import hu.unideb.inf.model.User;
import hu.unideb.inf.model.WeightEntry;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;

public class UserController {

    private Database database;

    @FXML
    private TextField nameField;
    @FXML
    private TextField heightField;
    @FXML
    private TextField weightField;
    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private ComboBox<Sex> sexCombo;
    @FXML
    private ComboBox<ActivityLevel> activityCombo;
    @FXML
    private ComboBox<Goal> goalCombo;
    @FXML
    private TextField newWeightField;

    @FXML
    private Label userErrorLabel;
    @FXML
    private Label weightErrorLabel;

    @FXML
    private Button saveUserButton;
    @FXML
    private Button updateWeightButton;

    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, String> colName;
    @FXML
    private TableColumn<User, String> colAge;
    @FXML
    private TableColumn<User, String> colHeight;
    @FXML
    private TableColumn<User, String> colWeight;
    @FXML
    private TableColumn<User, String> colGoal;

    @FXML
    private void initialize() {
        sexCombo.getItems().setAll(Sex.values());
        activityCombo.getItems().setAll(ActivityLevel.values());
        goalCombo.getItems().setAll(Goal.values());
        activityCombo.setValue(ActivityLevel.MERSEKELT);
        goalCombo.setValue(Goal.TARTAS);

        colName.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getName()));
        colAge.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getAge())));
        colHeight.setCellValueFactory(c -> new ReadOnlyStringWrapper(format(c.getValue().getHeightCm()) + " cm"));
        colWeight.setCellValueFactory(c -> new ReadOnlyStringWrapper(format(currentWeight(c.getValue())) + " kg"));
        colGoal.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getGoal().toString()));

        setupButton(saveUserButton, updateWeightButton);
        setupComboBox(sexCombo, activityCombo, goalCombo);

        clearErrorOnEdit(userErrorLabel, nameField, heightField, weightField, birthDatePicker, sexCombo, activityCombo, goalCombo);
        clearErrorOnEdit(weightErrorLabel, newWeightField, userTable);
    }

    public void setDatabase(Database database) {
        this.database = database;
        reloadUsers();
    }

    @FXML
    void handleSaveUser(ActionEvent event) {
        clearValidation(userErrorLabel, nameField, heightField, weightField, birthDatePicker, sexCombo, activityCombo, goalCombo);
        try {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            if (name.isEmpty()) {
                failField(nameField, "Add meg a nevet!");
            }
            double height = parsePositive(heightField, "Magasság");
            double weight = parsePositive(weightField, "Testsúly");
            LocalDate birthDate = birthDatePicker.getValue();
            if (birthDate == null || !birthDate.isBefore(LocalDate.now())) {
                failField(birthDatePicker, "Adj meg egy érvényes születési dátumot!");
            }
            if (sexCombo.getValue() == null) {
                failField(sexCombo, "Válaszd ki a nemet!");
            }
            if (activityCombo.getValue() == null) {
                failField(activityCombo, "Válaszd ki az aktivitást!");
            }
            if (goalCombo.getValue() == null) {
                failField(goalCombo, "Válaszd ki a célt!");
            }

            User user = new User(name, height, birthDate, sexCombo.getValue(),
                    activityCombo.getValue(), goalCombo.getValue());
            database.getUserDao().create(user);
            database.getWeightDao().create(new WeightEntry(user, LocalDate.now(), weight));

            clearForm();
            reloadUsers();
        } catch (FieldValidationException e) {
            showFieldError(userErrorLabel, e.getField(), e.getMessage());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Mentés sikertelen: " + e.getMessage());
        }
    }

    @FXML
    void handleUpdateWeight(ActionEvent event) {
        clearValidation(weightErrorLabel, newWeightField, userTable);
        try {
            User user = userTable.getSelectionModel().getSelectedItem();
            if (user == null) {
                failField(userTable, "Válassz ki egy felhasználót!");
            }
            double weight = parsePositive(newWeightField, "Testsúly");
            if (!database.addTodayWeight(user, weight)) {
                failField(newWeightField, "Ma már rögzítettél súlyt!");
            }

            newWeightField.clear();
            userTable.refresh();
        } catch (FieldValidationException e) {
            showFieldError(weightErrorLabel, e.getField(), e.getMessage());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Mentés sikertelen: " + e.getMessage());
        }
    }

    private void reloadUsers() {
        try {
            userTable.getItems().setAll(database.getUserDao().queryForAll());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Adatbázis hiba: " + e.getMessage());
        }
    }

    private double currentWeight(User user) {
        try {
            return database.getCurrentWeight(user);
        } catch (SQLException e) {
            return 0;
        }
    }

    private void clearForm() {
        nameField.clear();
        heightField.clear();
        weightField.clear();
        birthDatePicker.setValue(null);
        sexCombo.setValue(null);
        activityCombo.setValue(ActivityLevel.MERSEKELT);
        goalCombo.setValue(Goal.TARTAS);
    }

    static void setupButton(Button... buttons) {
        for (Button btn : buttons) {
            if (btn == null) continue;

            final boolean isPrimary = btn.getStyleClass().contains("button-primary");
            final boolean isDanger = btn.getStyleClass().contains("button-danger");

            final String baseBg = isPrimary ? "#5C4033" : (isDanger ? "#FDFBF8" : "#EBE2D6");
            final String sweepBg = isPrimary ? "#9E332B" : (isDanger ? "#F4D5D1" : "#D6C6B4");

            final DoubleProperty progress = new SimpleDoubleProperty(0.0);

            progress.addListener((obs, oldVal, newVal) -> {
                double p = newVal.doubleValue();
                if (p <= 0.001) {
                    btn.setStyle("");
                } else {
                    double feather = 35.0;
                    double startSolid = Math.max(0.0, p * (100.0 + feather) - feather);
                    double endFade = Math.min(100.0, startSolid + feather);

                    btn.setStyle(String.format(Locale.US,
                            "-fx-background-color: linear-gradient(to right, %s %.1f%%, %s %.1f%%);",
                            sweepBg, startSolid, baseBg, endFade));
                }
            });

            Timeline hoverIn = new Timeline(
                    new KeyFrame(Duration.millis(180),
                            new KeyValue(progress, 0.25, Interpolator.EASE_OUT))
            );

            Timeline hoverOut = new Timeline(
                    new KeyFrame(Duration.millis(180),
                            new KeyValue(progress, 0.0, Interpolator.EASE_OUT))
            );

            Timeline clickSweep = new Timeline(
                    new KeyFrame(Duration.millis(220),
                            new KeyValue(progress, 1.0, Interpolator.EASE_BOTH)),
                    new KeyFrame(Duration.millis(380),
                            new KeyValue(progress, 0.0, Interpolator.EASE_OUT))
            );

            btn.setOnMouseEntered(e -> {
                if (clickSweep.getStatus() != Animation.Status.RUNNING) {
                    hoverOut.stop();
                    hoverIn.playFromStart();
                }
            });

            btn.setOnMouseExited(e -> {
                if (clickSweep.getStatus() != Animation.Status.RUNNING) {
                    hoverIn.stop();
                    hoverOut.playFromStart();
                }
            });

            btn.addEventHandler(ActionEvent.ACTION, e -> {
                hoverIn.stop();
                hoverOut.stop();
                clickSweep.playFromStart();
            });
        }
    }

    static void setupComboBox(ComboBox<?>... combos) {
        for (ComboBox<?> combo : combos) {
            if (combo == null) continue;

            combo.setOnShown(e -> {
                for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
                    if (window.isShowing() && window instanceof javafx.stage.PopupWindow && window.getScene() != null) {
                        Node listView = window.getScene().getRoot().lookup(".list-view");
                        if (listView != null) {
                            listView.setOpacity(0.0);
                            listView.setTranslateY(-8.0);

                            javafx.animation.FadeTransition fade =
                                    new javafx.animation.FadeTransition(Duration.millis(150), listView);
                            fade.setFromValue(0.0);
                            fade.setToValue(1.0);

                            javafx.animation.TranslateTransition slide =
                                    new javafx.animation.TranslateTransition(Duration.millis(150), listView);
                            slide.setFromY(-8.0);
                            slide.setToY(0.0);
                            slide.setInterpolator(Interpolator.EASE_OUT);

                            fade.play();
                            slide.play();
                        }
                    }
                }
            });
        }
    }

    static class FieldValidationException extends RuntimeException {
        private final Node field;

        FieldValidationException(Node field, String message) {
            super(message);
            this.field = field;
        }

        Node getField() {
            return field;
        }
    }

    static void failField(Node field, String message) {
        throw new FieldValidationException(field, message);
    }

    static void showFieldError(Label errorLabel, Node field, String message) {
        if (field != null && !field.getStyleClass().contains("field-error")) {
            field.getStyleClass().add("field-error");
        }
        if (errorLabel != null) {
            errorLabel.setText(message);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }
    static void clearValidation(Label errorLabel, Node... fields) {
        if (errorLabel != null) {
            errorLabel.setText("");
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
        for (Node field : fields) {
            if (field != null) {
                field.getStyleClass().remove("field-error");
            }
        }
    }
    static void clearErrorOnEdit(Label errorLabel, Node... fields) {
        for (Node node : fields) {
            if (node instanceof TextField tf) {
                tf.textProperty().addListener((obs, o, n) -> clearValidation(errorLabel, tf));
            } else if (node instanceof ComboBox tv) {
                tv.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> clearValidation(errorLabel, tv));
            }
        }
    }
    static String format(double value) {
        return value == Math.rint(value) ? String.format("%.0f", value) : String.format("%.1f", value);
    }
    static double parsePositive(TextField field, String what) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            failField(field, what + ": a mező nem maradhat üresen!");
        }
        double value;
        try {
            value = Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            failField(field, what + ": adj meg egy számot!");
            return 0;
        }
        if (!Double.isFinite(value) || value <= 0) {
            failField(field, what + ": pozitív számot adj meg!");
        }
        return value;
    }
    static void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}