package com.example.demo;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ContactController {
    @FXML private Label titleLabel;
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private TextArea notesField;
    @FXML private Label errorLabel;

    private Person person;
    private boolean saved;

    public void setPerson(Person person, String title) {
        this.person = person;
        saved = false;
        titleLabel.setText(title);
        nameField.setText(person.getPip());
        phoneField.setText(person.getPhone());
        emailField.setText(person.getEmail());
        addressField.setText(person.getAddress());
        notesField.setText(person.getNotes());
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    public boolean isSaved() {
        return saved;
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (name.isEmpty()) {
            showError("Введи ім’я контакту.", nameField);
            return;
        }
        if (!phone.matches("[+0-9() .-]+") || !phone.matches(".*[0-9].*")) {
            showError("Введи номер телефону цифрами.", phoneField);
            return;
        }
        if (!email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            showError("Введи email у форматі name@example.com.", emailField);
            return;
        }

        person.setPip(name);
        person.setPhone(phone);
        person.setEmail(email);
        person.setAddress(addressField.getText().trim());
        person.setNotes(notesField.getText().trim());
        saved = true;
        onCancel();
    }

    private void showError(String message, TextField field) {
        errorLabel.setText(message);
        errorLabel.setManaged(true);
        errorLabel.setVisible(true);
        ((Stage) errorLabel.getScene().getWindow()).sizeToScene();
        field.requestFocus();
    }

    @FXML
    private void onCancel() {
        nameField.getScene().getWindow().hide();
    }
}
