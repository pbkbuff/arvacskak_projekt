package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import hu.unideb.inf.model.DiaryEntry;
import hu.unideb.inf.model.Food;
import hu.unideb.inf.model.MealCategory;
import hu.unideb.inf.model.Sex;
import hu.unideb.inf.model.User;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class LogController {

    private Database database;

    @FXML
    private ComboBox<User> userCombo;
    @FXML
    private DatePicker datePicker;
    @FXML
    private ComboBox<MealCategory> mealCombo;
    @FXML
    private ComboBox<Food> foodCombo;
    @FXML
    private TextField amountField;
    @FXML
    private Label logErrorLabel;
    @FXML
    private Button addEntryButton;

    @FXML
    private Canvas macroRingCanvas;
    @FXML
    private Label calorieSummaryLabel;
    @FXML
    private Label macroSummaryLabel;
    @FXML
    private ProgressBar calorieProgress;

    @FXML
    private TableView<DiaryEntry> entryTable;
    @FXML
    private TableColumn<DiaryEntry, String> colMeal;
    @FXML
    private TableColumn<DiaryEntry, String> colFood;
    @FXML
    private TableColumn<DiaryEntry, String> colAmount;
    @FXML
    private TableColumn<DiaryEntry, String> colKcal;
    @FXML
    private TableColumn<DiaryEntry, String> colMacros;

    private final DoubleProperty animProtein = new SimpleDoubleProperty(0);
    private final DoubleProperty animCarbs = new SimpleDoubleProperty(0);
    private final DoubleProperty animFat = new SimpleDoubleProperty(0);
    private final DoubleProperty animRatioP = new SimpleDoubleProperty(0);
    private final DoubleProperty animRatioC = new SimpleDoubleProperty(0);
    private final DoubleProperty animRatioF = new SimpleDoubleProperty(0);
    private Timeline ringTimeline;

    @FXML
    private void initialize() {
        colMeal.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getMealCategory().getName()));
        colFood.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFood().getName()));
        colAmount.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getAmountG()) + " g"));
        colKcal.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getKcal()) + " kcal"));
        colMacros.setCellValueFactory(c -> {
            DiaryEntry e = c.getValue();
            double factor = e.getAmountG() / 100.0;
            return new ReadOnlyStringWrapper(String.format("%s / %s / %s",
                    UserController.format(e.getFood().getProtein() * factor),
                    UserController.format(e.getFood().getFat() * factor),
                    UserController.format(e.getFood().getCarbs() * factor)));
        });

        datePicker.setValue(LocalDate.now());
        userCombo.valueProperty().addListener((obs, oldValue, newValue) -> reloadEntries());
        datePicker.valueProperty().addListener((obs, oldValue, newValue) -> reloadEntries());

        UserController.setupButton(addEntryButton);
        UserController.setupComboBox(userCombo, mealCombo, foodCombo);
        UserController.clearErrorOnEdit(logErrorLabel, userCombo, datePicker, mealCombo, foodCombo, amountField);

        animRatioP.addListener((obs, o, n) -> renderMacroRings());
        animRatioC.addListener((obs, o, n) -> renderMacroRings());
        animRatioF.addListener((obs, o, n) -> renderMacroRings());
        animProtein.addListener((obs, o, n) -> renderMacroRings());
        animCarbs.addListener((obs, o, n) -> renderMacroRings());
        animFat.addListener((obs, o, n) -> renderMacroRings());

        renderMacroRings();
    }

    public void setDatabase(Database database) {
        this.database = database;
        refresh();
    }

    public void refresh() {
        try {
            User user = userCombo.getValue();
            MealCategory meal = mealCombo.getValue();
            Food food = foodCombo.getValue();

            long userId = user != null ? user.getId() : -1L;
            long mealId = meal != null ? meal.getId() : -1L;
            long foodId = food != null ? food.getId() : -1L;

            reloadUsers(database.getUserDao().queryForAll(), userId);
            reloadMeals(database.getMealCategoryDao().queryBuilder().orderBy("sorrend", true).query(), mealId);
            reloadFoods(database.getFoodsByName(), foodId);
            reloadEntries();
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Adatbázis hiba: " + e.getMessage());
        }
    }

    @FXML
    void handleAddEntry(ActionEvent event) {
        UserController.clearValidation(logErrorLabel, userCombo, datePicker, mealCombo, foodCombo, amountField);
        try {
            User user = userCombo.getValue();
            LocalDate date = datePicker.getValue();
            MealCategory meal = mealCombo.getValue();
            Food food = foodCombo.getValue();
            if (user == null) {
                UserController.failField(userCombo, "Válassz ki egy felhasználót!");
            }
            if (date == null || date.isAfter(LocalDate.now())) {
                UserController.failField(datePicker, "Válassz mai vagy korábbi napot!");
            }
            if (meal == null) {
                UserController.failField(mealCombo, "Válaszd ki az étkezést!");
            }
            if (food == null) {
                UserController.failField(foodCombo, "Válaszd ki az ételt!");
            }
            double amount = UserController.parsePositive(amountField, "Mennyiség");

            database.getDiaryDao().create(new DiaryEntry(user, date, meal, food, amount));

            foodCombo.getSelectionModel().clearSelection();
            foodCombo.setValue(null);
            amountField.clear();
            reloadEntries();
        } catch (UserController.FieldValidationException e) {
            UserController.showFieldError(logErrorLabel, e.getField(), e.getMessage());
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Mentés sikertelen: " + e.getMessage());
        }
    }

    private void reloadEntries() {
        User user = userCombo.getValue();
        LocalDate date = datePicker.getValue();
        if (database == null || user == null || date == null) {
            entryTable.getItems().clear();
            updateSummary(null, List.of());
            return;
        }
        try {
            List<DiaryEntry> entries = database.getDiaryEntries(user, date);
            entryTable.getItems().setAll(entries);
            updateSummary(user, entries);
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Adatbázis hiba: " + e.getMessage());
        }
    }

    private void updateSummary(User user, List<DiaryEntry> entries) {
        double totalKcal = 0, totalProtein = 0, totalFat = 0, totalCarbs = 0;
        for (DiaryEntry entry : entries) {
            double factor = entry.getAmountG() / 100.0;
            totalKcal += entry.getKcal();
            totalProtein += entry.getFood().getProtein() * factor;
            totalFat += entry.getFood().getFat() * factor;
            totalCarbs += entry.getFood().getCarbs() * factor;
        }

        if (user == null) {
            calorieSummaryLabel.setText(UserController.format(totalKcal) + " / — kcal");
            macroSummaryLabel.setText("Válassz felhasználót a napi célhoz.");
            calorieProgress.setProgress(0);
            animateMacroRings(totalProtein, totalCarbs, totalFat, 0);
            return;
        }

        double targetKcal = calculateTargetKcal(user);
        calorieSummaryLabel.setText(String.format("%s / %s kcal",
                UserController.format(totalKcal),
                targetKcal > 0 ? UserController.format(targetKcal) : "—"));

        if (targetKcal > 0) {
            double targetProtein = (targetKcal * 0.25) / 4.0;
            double targetCarbs = (targetKcal * 0.50) / 4.0;
            double targetFat = (targetKcal * 0.25) / 9.0;

            macroSummaryLabel.setText(String.format("Cél: %s g fehérje • %s g szénhidrát • %s g zsír",
                    UserController.format(targetProtein),
                    UserController.format(targetCarbs),
                    UserController.format(targetFat)));

            calorieProgress.setProgress(Math.min(totalKcal / targetKcal, 1.0));
            boolean over = totalKcal > targetKcal;
            calorieProgress.getStyleClass().remove("calorie-bar-over");
            calorieSummaryLabel.getStyleClass().removeAll("stat-value-accent", "stat-value-over");
            if (over) {
                calorieProgress.getStyleClass().add("calorie-bar-over");
                calorieSummaryLabel.getStyleClass().add("stat-value-over");
            } else {
                calorieSummaryLabel.getStyleClass().add("stat-value-accent");
            }
        } else {
            calorieProgress.setProgress(0);
        }
        animateMacroRings(totalProtein, totalCarbs, totalFat, targetKcal);
    }
    private void animateMacroRings(double protein, double carbs, double fat, double targetKcal) {
        double targetP = targetKcal > 0 ? (targetKcal * 0.25) / 4.0 : 120.0;
        double targetC = targetKcal > 0 ? (targetKcal * 0.50) / 4.0 : 250.0;
        double targetF = targetKcal > 0 ? (targetKcal * 0.25) / 9.0 : 70.0;
        double targetRatioP = Math.min(1.0, Math.max(0.0, protein / targetP));
        double targetRatioC = Math.min(1.0, Math.max(0.0, carbs / targetC));
        double targetRatioF = Math.min(1.0, Math.max(0.0, fat / targetF));
        if (ringTimeline != null) {
            ringTimeline.stop();
        }
        ringTimeline = new Timeline(
                new KeyFrame(Duration.millis(420),
                        new KeyValue(animProtein, protein, Interpolator.EASE_OUT),
                        new KeyValue(animCarbs, carbs, Interpolator.EASE_OUT),
                        new KeyValue(animFat, fat, Interpolator.EASE_OUT),
                        new KeyValue(animRatioP, targetRatioP, Interpolator.EASE_OUT),
                        new KeyValue(animRatioC, targetRatioC, Interpolator.EASE_OUT),
                        new KeyValue(animRatioF, targetRatioF, Interpolator.EASE_OUT)
                )
        );
        ringTimeline.playFromStart();
    }
    private void renderMacroRings() {
        if (macroRingCanvas == null) return;
        GraphicsContext gc = macroRingCanvas.getGraphicsContext2D();
        double w = macroRingCanvas.getWidth();
        double h = macroRingCanvas.getHeight();
        gc.clearRect(0, 0, w, h);
        double cx = w / 2.0;
        double cy = h * 0.54;
        double startAngle = 225.0;
        double fullSweep = -270.0;
        double strokeWidth = 7.5;
        double gap = 10.5;
        drawSingleArc(gc, cx, cy, 62.0, strokeWidth, startAngle, fullSweep, animRatioP.get(),
                Color.web("#9E332B"), Color.web("#9E332B", 0.16));
        drawSingleArc(gc, cx, cy, 62.0 - gap, strokeWidth, startAngle, fullSweep, animRatioC.get(),
                Color.web("#7D533E"), Color.web("#7D533E", 0.16));
        drawSingleArc(gc, cx, cy, 62.0 - 2 * gap, strokeWidth, startAngle, fullSweep, animRatioF.get(),
                Color.web("#B88346"), Color.web("#B88346", 0.18));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11.5));
        gc.setFill(Color.web("#9E332B"));
        gc.fillText("F: " + UserController.format(animProtein.get()) + " g", cx, cy - 13);
        gc.setFill(Color.web("#7D533E"));
        gc.fillText("Sz: " + UserController.format(animCarbs.get()) + " g", cx, cy + 2);
        gc.setFill(Color.web("#9C6B32"));
        gc.fillText("Zs: " + UserController.format(animFat.get()) + " g", cx, cy + 17);
    }
    private void drawSingleArc(GraphicsContext gc, double cx, double cy, double radius,
                               double strokeWidth, double startAngle, double fullSweep,
                               double ratio, Color activeColor, Color trackColor) {
        double d = radius * 2.0;
        double x = cx - radius;
        double y = cy - radius;
        gc.setLineWidth(strokeWidth);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(trackColor);
        gc.strokeArc(x, y, d, d, startAngle, fullSweep, ArcType.OPEN);
        if (ratio > 0.005) {
            gc.setStroke(activeColor);
            gc.strokeArc(x, y, d, d, startAngle, fullSweep * ratio, ArcType.OPEN);
        }
    }
    private double calculateTargetKcal(User user) {
        try {
            double weight = database.getCurrentWeight(user);
            if (weight <= 0) return 0;
            double bmr = 10 * weight + 6.25 * user.getHeightCm() - 5 * user.getAge()
                    + (user.getSex() == Sex.FERFI ? 5 : -161);
            double tdee = bmr * user.getActivity().getMultiplier();
            return Math.max(1200, Math.round(tdee + user.getGoal().getKcalAdjustment()));
        } catch (SQLException e) {
            return 0;
        }
    }
    private void reloadUsers(List items, long selectedId) {
        userCombo.getItems().setAll(items);
        User selected = null;
        for (User u : userCombo.getItems()) {
            if (u.getId() == selectedId) {
                selected = u;
                break;
            }
        }
        userCombo.setValue(selected);
    }
    private void reloadMeals(List items, long selectedId) {
        mealCombo.getItems().setAll(items);
        MealCategory selected = null;
        for (MealCategory m : mealCombo.getItems()) {
            if (m.getId() == selectedId) {
                selected = m;
                break;
            }
        }
        mealCombo.setValue(selected);
    }
    private void reloadFoods(List items, long selectedId) {
        foodCombo.getItems().setAll(items);
        Food selected = null;
        for (Food f : foodCombo.getItems()) {
            if (f.getId() == selectedId) {
                selected = f;
                break;
            }
        }
        foodCombo.setValue(selected);
    }
}