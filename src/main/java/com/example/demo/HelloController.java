package com.example.demo;

import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HelloController {
    @FXML private TableView<Person> contactsTable;
    @FXML private TableColumn<Person, String> pipColumn;
    @FXML private TableColumn<Person, String> phoneColumn;
    @FXML private TextField searchField;
    @FXML private MenuItem copyPhoneItem;
    @FXML private MenuItem viewContactItem;
    @FXML private Label countLabel;
    @FXML private Label emptyListLabel;
    @FXML private Label statusLabel;
    @FXML private Label contactPlaceholder;
    @FXML private ScrollPane contactDetails;
    @FXML private HBox contactActions;
    @FXML private Label contactInitial;
    @FXML private Label detailName;
    @FXML private Label detailPhone;
    @FXML private Label detailEmail;
    @FXML private Label detailAddress;
    @FXML private Label detailNotes;

    private final CollectionAddressBook addressBookImpl = new CollectionAddressBook();
    private final FilteredList<Person> filteredContacts = new FilteredList<>(addressBookImpl.getPersonList());
    private final ContactStore contactStore = new ContactStore(ContactStore.defaultFile());

    private Stage newStage;
    private Stage editDialogStage;
    private ContactController contactController;
    private Stage otherLabsStage;
    private OtherLabsController otherLabsController;

    public void setNewStage(Stage newStage) {
        this.newStage = newStage;
    }

    @FXML
    private void initialize() {
        pipColumn.setCellValueFactory(cell -> cell.getValue().pipProperty());
        pipColumn.setComparator(String.CASE_INSENSITIVE_ORDER);
        phoneColumn.setCellValueFactory(cell -> cell.getValue().phoneProperty());

        SortedList<Person> sortedContacts = new SortedList<>(filteredContacts);
        sortedContacts.comparatorProperty().bind(contactsTable.comparatorProperty());
        contactsTable.setItems(sortedContacts);
        copyPhoneItem.disableProperty().bind(contactsTable.getSelectionModel().selectedItemProperty().isNull());
        viewContactItem.disableProperty().bind(copyPhoneItem.disableProperty());
        contactsTable.setRowFactory(table -> {
            TableRow<Person> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                    contactsTable.getSelectionModel().select(row.getItem());
                    onViewContact();
                }
            });
            return row;
        });
        contactsTable.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                event.consume();
                onViewContact();
            }
        });
        contactsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            showContactDetails(selected);
            statusLabel.setText("");
        });
        searchField.textProperty().addListener((obs, old, query) -> filterContacts(query));
        addressBookImpl.getPersonList().addListener((ListChangeListener<Person>) change -> updateCount());

        updateCount();
    }

    void loadContacts() {
        try {
            addressBookImpl.getPersonList().setAll(contactStore.load());
        } catch (IOException exception) {
            showStorageError("Не вдалося відкрити файл контактів.");
        }
    }

    @FXML
    void openWindow(ActionEvent event) {
        Button clickedButton = (Button) event.getSource();
        switch (clickedButton.getId()) {
            case "btnAdd":
                onAdd();
                break;
            case "btnEdit":
                onEdit();
                break;
            case "btnDelete":
                onDelete();
                break;
            case "btnOtherLabs":
                onOtherLabs();
                break;
        }
    }

    public void onAdd() {
        Person person = new Person();
        if (showContactDialog(person, "Новий контакт")) {
            List<Person> updated = new ArrayList<>(addressBookImpl.getPersonList());
            updated.add(person);
            if (!saveContacts(updated)) return;
            addressBookImpl.add(person);
            searchField.clear();
            contactsTable.getSelectionModel().select(person);
            contactsTable.scrollTo(person);
            statusLabel.setText("Контакт додано");
        }
    }

    public void onEdit() {
        Person selected = contactsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Вибери контакт у таблиці");
            return;
        }
        Person edited = new Person(selected.getPip(), selected.getPhone(), selected.getEmail(),
                selected.getAddress(), selected.getNotes());
        if (showContactDialog(edited, "Редагування контакту")) {
            List<Person> updated = new ArrayList<>(addressBookImpl.getPersonList());
            updated.set(updated.indexOf(selected), edited);
            if (!saveContacts(updated)) return;
            addressBookImpl.replace(selected, edited);
            if (contactsTable.getItems().contains(edited)) contactsTable.getSelectionModel().select(edited);
            statusLabel.setText("Зміни збережено");
        }
    }

    @FXML
    private void onViewContact() {
        Person selected = contactsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showContactDetails(selected);
            contactDetails.requestFocus();
        }
    }

    private void showContactDetails(Person person) {
        boolean selected = person != null;
        contactPlaceholder.setVisible(!selected);
        contactPlaceholder.setManaged(!selected);
        contactDetails.setVisible(selected);
        contactDetails.setManaged(selected);
        contactActions.setVisible(selected);
        contactActions.setManaged(selected);
        if (selected) {
            detailName.setText(person.getPip());
            contactInitial.setText(surnameInitial(person.getPip()));
            detailPhone.setText(contactValue(person.getPhone()));
            detailEmail.setText(contactValue(person.getEmail()));
            detailAddress.setText(contactValue(person.getAddress()));
            detailNotes.setText(contactValue(person.getNotes()));
            contactDetails.setVvalue(0);
        }
    }

    private String surnameInitial(String fullName) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) return "—";
        String[] words = name.split("\\s+");
        String surname = words[words.length - 1];
        return new String(Character.toChars(surname.codePointAt(0))).toUpperCase(Locale.ROOT);
    }

    private String contactValue(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value;
    }

    private boolean showContactDialog(Person person, String title) {
        try {
            if (editDialogStage == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("contact-dialog.fxml"));
                Parent root = loader.load();
                contactController = loader.getController();
                editDialogStage = new Stage();
                editDialogStage.setScene(new Scene(root));
                editDialogStage.setResizable(false);
                editDialogStage.initModality(Modality.WINDOW_MODAL);
                editDialogStage.initOwner(newStage);
                editDialogStage.getIcons().addAll(newStage.getIcons());
            }
            editDialogStage.setTitle(title);
            contactController.setPerson(person, title);
            editDialogStage.sizeToScene();
            editDialogStage.showAndWait();
            return contactController.isSaved();
        } catch (IOException exception) {
            showLoadError("Не вдалося відкрити форму контакту.");
            return false;
        }
    }

    private void onDelete() {
        Person selected = contactsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Вибери контакт у таблиці");
            return;
        }
        ButtonType cancel = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType delete = new ButtonType("Видалити", ButtonBar.ButtonData.OK_DONE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Видалити контакт «" + selected.getPip() + "»?", cancel, delete);
        alert.setTitle("Видалення контакту");
        alert.setHeaderText(null);
        styleAlert(alert);
        ((Button) alert.getDialogPane().lookupButton(delete)).setDefaultButton(false);
        ((Button) alert.getDialogPane().lookupButton(cancel)).setDefaultButton(true);
        if (alert.showAndWait().orElse(cancel) == delete) {
            List<Person> updated = new ArrayList<>(addressBookImpl.getPersonList());
            updated.remove(selected);
            if (!saveContacts(updated)) return;
            addressBookImpl.delete(selected);
            statusLabel.setText("Контакт видалено");
        }
    }

    private boolean saveContacts(List<Person> contacts) {
        try {
            contactStore.save(contacts);
            return true;
        } catch (IOException exception) {
            showStorageError("Не вдалося зберегти зміни. Перевір доступ до файлу або перезапусти програму.");
            return false;
        }
    }

    private void showStorageError(String message) {
        statusLabel.setText("Помилка файлу контактів");
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Файл контактів");
        alert.setHeaderText(null);
        alert.getDialogPane().setExpandableContent(new Label(contactStore.location()));
        styleAlert(alert);
        alert.showAndWait();
    }

    @FXML
    private void onCopyPhone() {
        Person selected = contactsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        ClipboardContent content = new ClipboardContent();
        content.putString(selected.getPhone());
        if (Clipboard.getSystemClipboard().setContent(content)) {
            statusLabel.setText("Номер скопійовано");
        }
    }

    @FXML
    private void onSearch() {
        filterContacts(searchField.getText());
    }

    @FXML
    private void onClearSearch() {
        searchField.clear();
        searchField.requestFocus();
    }

    private void filterContacts(String query) {
        String nameQuery = query.trim().toLowerCase(Locale.ROOT);
        String phoneQuery = nameQuery.replaceAll("\\D", "");
        boolean looksLikePhone = !phoneQuery.isEmpty() && nameQuery.matches("[+0-9() .-]+");
        filteredContacts.setPredicate(person -> nameQuery.isEmpty()
                || person.getPip().toLowerCase(Locale.ROOT).contains(nameQuery)
                || person.getEmail().toLowerCase(Locale.ROOT).contains(nameQuery)
                || person.getPhone().contains(nameQuery)
                || (looksLikePhone && person.getPhone().replaceAll("\\D", "").contains(phoneQuery)));
        updateCount();
    }

    private void updateCount() {
        int total = addressBookImpl.getPersonList().size();
        countLabel.setText(searchField.getText().trim().isEmpty()
                ? "Кількість записів: " + total
                : "Знайдено: " + filteredContacts.size() + " із " + total);
        emptyListLabel.setText(searchField.getText().trim().isEmpty()
                ? "Контактів поки немає. Натисни «Додати», щоб створити перший запис."
                : "За цим запитом нічого не знайдено");
    }

    public void onOtherLabs() {
        try {
            if (otherLabsStage == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("otherlab-view.fxml"));
                Parent root = loader.load();
                otherLabsController = loader.getController();
                otherLabsStage = new Stage();
                otherLabsStage.setScene(new Scene(root));
                otherLabsStage.setTitle("Other Labs — практичні №6 та №7");
                otherLabsStage.setMinWidth(980);
                otherLabsStage.setMinHeight(650);
                otherLabsStage.initModality(Modality.WINDOW_MODAL);
                otherLabsStage.initOwner(newStage);
                otherLabsStage.getIcons().addAll(newStage.getIcons());
                otherLabsStage.setOnHidden(event -> otherLabsController.onWindowHidden());
            }
            otherLabsStage.showAndWait();
        } catch (IOException exception) {
            showLoadError("Не вдалося відкрити Other Labs.");
        }
    }

    private void showLoadError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Помилка відкриття");
        alert.setHeaderText(null);
        styleAlert(alert);
        alert.showAndWait();
    }

    private void styleAlert(Alert alert) {
        alert.initOwner(newStage);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("style.css").toExternalForm());
    }

    public void dispose() {
        if (otherLabsController != null) otherLabsController.dispose();
    }
}
