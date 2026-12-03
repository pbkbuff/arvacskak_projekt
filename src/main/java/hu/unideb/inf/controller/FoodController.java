package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import hu.unideb.inf.model.Food;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;

public class FoodController {

    private Database database;

    @FXML
    private TextField nameField;
    @FXML
    private TextField kcalField;
    @FXML
    private TextField proteinField;
    @FXML
    private TextField fatField;
    @FXML
    private TextField carbsField;

    @FXML
    private TableView<Food> foodTable;
    @FXML
    private TableColumn<Food, String> colName;
    @FXML
    private TableColumn<Food, String> colKcal;
    @FXML
    private TableColumn<Food, String> colProtein;
    @FXML
    private TableColumn<Food, String> colFat;
    @FXML
    private TableColumn<Food, String> colCarbs;

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getName()));
        colKcal.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getKcal()) + " kcal"));
        colProtein.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getProtein()) + " g"));
        colFat.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getFat()) + " g"));
        colCarbs.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                UserController.format(c.getValue().getCarbs()) + " g"));
    }

    public void setDatabase(Database database) {
        this.database = database;
        reloadFoods();
    }

    @FXML
    void handleSaveFood(ActionEvent event) {
        try {
            String name = nameField.getText().trim().replaceAll("\\s+", " ");
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Add meg az étel nevét!");
            }
            Food food = new Food(name,
                    parseNonNegative(kcalField, "Kalória"),
                    parseNonNegative(proteinField, "Fehérje"),
                    parseNonNegative(fatField, "Zsír"),
                    parseNonNegative(carbsField, "Szénhidrát"));
            if (!database.addFood(food)) {
                throw new IllegalArgumentException("Már van ilyen nevű étel!");
            }

            clearForm();
            reloadFoods();
        } catch (IllegalArgumentException e) {
            UserController.showAlert(Alert.AlertType.WARNING, e.getMessage());
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Mentés sikertelen: " + e.getMessage());
        }
    }

    private void reloadFoods() {
        try {
            foodTable.getItems().setAll(database.getFoodsByName());
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Adatbázis hiba: " + e.getMessage());
        }
    }

    private void clearForm() {
        nameField.clear();
        kcalField.clear();
        proteinField.clear();
        fatField.clear();
        carbsField.clear();
    }

    // a 0 megengedett, pl. a csirkemellben nincs szenhidrat
    private static double parseNonNegative(TextField field, String what) {
        double value;
        try {
            value = Double.parseDouble(field.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(what + ": adj meg egy számot!");
        }
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(what + ": nem lehet negatív szám!");
        }
        return value;
    }
}
