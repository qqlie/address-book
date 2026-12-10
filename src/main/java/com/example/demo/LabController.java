package com.example.demo;

import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LabController {
    @FXML private CheckBox checkConsistency;
    @FXML private CheckBox checkFriendly;
    @FXML private CheckBox checkFlexible;
    @FXML private CheckBox checkComplex;
    @FXML private ChoiceBox<String> choiceAnswer;
    @FXML private ComboBox<String> comboAnswer;
    @FXML private RadioButton radioProperties;
    @FXML private ToggleGroup radioGroup;
    @FXML private Label result1;
    @FXML private Label result2;
    @FXML private Label result3;
    @FXML private Label result4;
    @FXML private Label totalLabel;

    // Кожне запитання приносить не більше одного бала.
    private final boolean[] correct = new boolean[4];
    private final boolean[] checked = new boolean[4];

    @FXML
    private void initialize() {
        checkConsistency.selectedProperty().addListener((o, old, value) -> clearResult(0, result1));
        checkFriendly.selectedProperty().addListener((o, old, value) -> clearResult(0, result1));
        checkFlexible.selectedProperty().addListener((o, old, value) -> clearResult(0, result1));
        checkComplex.selectedProperty().addListener((o, old, value) -> clearResult(0, result1));
        choiceAnswer.valueProperty().addListener((o, old, value) -> clearResult(1, result2));
        comboAnswer.valueProperty().addListener((o, old, value) -> clearResult(2, result3));
        radioGroup.selectedToggleProperty().addListener((o, old, value) -> clearResult(3, result4));

        MenuItem checkItem = new MenuItem("Перевірити всі відповіді");
        checkItem.setOnAction(event -> onCheckAll());
        MenuItem clearItem = new MenuItem("Очистити відповіді");
        clearItem.setOnAction(event -> onClear());
        totalLabel.setContextMenu(new ContextMenu(checkItem, clearItem));
        updateTotal();
    }

    @FXML
    private void onCheck1() {
        showResult(0, result1, checkConsistency.isSelected() && checkFriendly.isSelected()
                && checkFlexible.isSelected() && !checkComplex.isSelected());
    }

    @FXML
    private void onCheck2() {
        showResult(1, result2, "Неправильно".equals(choiceAnswer.getValue()));
    }

    @FXML
    private void onCheck3() {
        showResult(2, result3, "TableView".equals(comboAnswer.getValue()));
    }

    @FXML
    private void onCheck4() {
        showResult(3, result4, radioProperties.isSelected());
    }

    private void showResult(int index, Label label, boolean answer) {
        correct[index] = answer;
        checked[index] = true;
        label.setText(answer ? "Правильно!" : "Неправильно. Спробуйте ще раз.");
        label.setStyle(answer ? "-fx-text-fill: #176344;" : "-fx-text-fill: #aa3128;");
        updateTotal();
    }

    private void clearResult(int index, Label label) {
        correct[index] = false;
        checked[index] = false;
        label.setText("");
        updateTotal();
    }

    private void updateTotal() {
        int count = 0;
        int completed = 0;
        for (int i = 0; i < correct.length; i++) {
            if (correct[i]) count++;
            if (checked[i]) completed++;
        }
        totalLabel.setText("Правильних відповідей: " + count + " із 4. Перевірено: " + completed + " із 4.");
    }

    @FXML
    private void onCheckAll() {
        onCheck1();
        onCheck2();
        onCheck3();
        onCheck4();
    }

    @FXML
    private void onClear() {
        checkConsistency.setSelected(false);
        checkFriendly.setSelected(false);
        checkFlexible.setSelected(false);
        checkComplex.setSelected(false);
        choiceAnswer.getSelectionModel().clearSelection();
        comboAnswer.getSelectionModel().clearSelection();
        radioGroup.selectToggle(null);
        clearResult(0, result1);
        clearResult(1, result2);
        clearResult(2, result3);
        clearResult(3, result4);
    }
}
