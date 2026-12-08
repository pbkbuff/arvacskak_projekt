package hu.unideb.inf.controller;

import hu.unideb.inf.db.Database;
import hu.unideb.inf.model.Food;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;

public class FoodController {

    private Database database;

    private Food selectedFood = null;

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
    private Button saveButton;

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

        //add selection listener to table, extract food object from table
        foodTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldFood, selectedFood) ->
                    {
                        this.selectedFood = selectedFood;
                        saveButton.setText(selectedFood != null ? "Módosítás mentése" : "Étel mentése");
                        //fill input fields
                        if (selectedFood != null){
                            nameField.setText(selectedFood.getName());
                            kcalField.setText(String.valueOf(selectedFood.getKcal()));
                            proteinField.setText(String.valueOf(selectedFood.getProtein()));
                            fatField.setText(String.valueOf(selectedFood.getFat()));
                            carbsField.setText(String.valueOf(selectedFood.getCarbs()));
                        }else {
                            nameField.setText("");
                            kcalField.setText("");
                            proteinField.setText("");
                            fatField.setText("");
                            carbsField.setText("");
                        }
                    }
        );
    }

    public void setDatabase(Database database) {
        this.database = database;
        reloadFoods();
    }

    Food getNewFood() {
            String name = nameField.getText().trim().replaceAll("\\s+", " ");
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Add meg az étel nevét!");
            }

            Food newFood = new Food(name,
                    parseNonNegative(kcalField, "Kalória"),
                    parseNonNegative(proteinField, "Fehérje"),
                    parseNonNegative(fatField, "Zsír"),
                    parseNonNegative(carbsField, "Szénhidrát"));

            if (checkLimit(fatField, carbsField, proteinField)) {
                throw new IllegalArgumentException("A zsír, szénhidrát és a fehérje összege nem haladhatja meg a 100g-ot!");
            }

        return newFood;
    }
    @FXML
    void handleFoodInput(ActionEvent event) {
        try {
            Food food;

            food = getNewFood();

            if (selectedFood != null) {
                food.setId(selectedFood.getId());
            }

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

    // ha nincs kijeloles, a listener nem fut le, ezert kell a clearForm is
    @FXML
    void handleNewFood(ActionEvent event) {
        foodTable.getSelectionModel().clearSelection();
        clearForm();
    }

    @FXML
    void handleDeleteFood(ActionEvent event) throws SQLException {
        if (selectedFood == null) {
            UserController.showAlert(Alert.AlertType.WARNING, "Ez az étel nem létezik");
            return;
        }
        //check that there is a food item selected and said food is not used in any log entry
        if(database.isFoodUsed(selectedFood)) {
            UserController.showAlert(Alert.AlertType.WARNING, "Ez az étel szerepel naplóbejegyzésben");
            return;
        }
        database.deleteFood(selectedFood);
        clearForm();
        reloadFoods();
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
            value = parseTextField(field);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(what + ": adj meg egy számot!");
        }
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(what + ": nem lehet negatív szám!");
        }
        return value;
    }

    private static Boolean checkLimit(TextField fatField, TextField carbsField, TextField proteinField) {
        double fatValue = parseTextField(fatField);
        double carbsValue = parseTextField(carbsField);
        double proteinValue = parseTextField(proteinField);

        double totalValue = fatValue + carbsValue + proteinValue;

        return totalValue > 100;
    }

    private static double parseTextField(TextField textField){
        return Double.parseDouble(textField.getText().trim().replace(',', '.'));
    }
}