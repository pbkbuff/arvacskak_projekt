package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import hu.unideb.inf.model.Food;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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
    private Label foodErrorLabel;

    @FXML
    private Button saveFoodButton;
    @FXML
    private Button deleteFoodButton;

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
        colKcal.setCellValueFactory(c -> new ReadOnlyStringWrapper(UserController.format(c.getValue().getKcal()) + " kcal"));
        colProtein.setCellValueFactory(c -> new ReadOnlyStringWrapper(UserController.format(c.getValue().getProtein()) + " g"));
        colFat.setCellValueFactory(c -> new ReadOnlyStringWrapper(UserController.format(c.getValue().getFat()) + " g"));
        colCarbs.setCellValueFactory(c -> new ReadOnlyStringWrapper(UserController.format(c.getValue().getCarbs()) + " g"));

        UserController.setupButton(saveFoodButton, deleteFoodButton);
        UserController.clearErrorOnEdit(foodErrorLabel, nameField, kcalField, proteinField, fatField, carbsField, foodTable);
    }

    public void setDatabase(Database database) {
        this.database = database;
        reloadFoods();
    }

    @FXML
    void handleFoodInput(ActionEvent event) {
        UserController.clearValidation(foodErrorLabel, nameField, kcalField, proteinField, fatField, carbsField, foodTable);
        try {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            if (name.isEmpty()) {
                UserController.failField(nameField, "Add meg az étel nevét!");
            }
            double kcal = parseNonNegative(kcalField, "Kalória");
            double protein = parseNonNegative(proteinField, "Fehérje");
            double fat = parseNonNegative(fatField, "Zsír");
            double carbs = parseNonNegative(carbsField, "Szénhidrát");

            database.getFoodDao().create(new Food(name, kcal, protein, fat, carbs));

            clearForm();
            reloadFoods();
        } catch (UserController.FieldValidationException e) {
            UserController.showFieldError(foodErrorLabel, e.getField(), e.getMessage());
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Mentés sikertelen: " + e.getMessage());
        }
    }

    @FXML
    void handleDeleteFood(ActionEvent event) {
        UserController.clearValidation(foodErrorLabel, nameField, kcalField, proteinField, fatField, carbsField, foodTable);
        try {
            Food selected = foodTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                UserController.failField(foodTable, "Válassz ki egy ételt a törléshez!");
            }
            database.getFoodDao().delete(selected);
            reloadFoods();
        } catch (UserController.FieldValidationException e) {
            UserController.showFieldError(foodErrorLabel, e.getField(), e.getMessage());
        } catch (SQLException e) {
            UserController.showAlert(Alert.AlertType.ERROR, "Törlés sikertelen: " + e.getMessage());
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

    private static double parseNonNegative(TextField field, String what) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            UserController.failField(field, what + ": a mező nem maradhat üresen!");
        }
        double value;
        try {
            value = Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            UserController.failField(field, what + ": adj meg egy számot!");
            return 0;
        }
        if (!Double.isFinite(value) || value < 0) {
            UserController.failField(field, what + ": nem negatív számot adj meg!");
        }
        return value;
    }
}
