package com.example.demo;

import javafx.fxml.FXML;
import javafx.scene.control.Tab;

public class OtherLabsController {
    @FXML private Tab mediaTab;
    // FXMLLoader передає контролер вкладеного FXML за назвою fx:id + Controller.
    @FXML private Lab7Controller lab7Controller;

    @FXML
    private void initialize() {
        mediaTab.selectedProperty().addListener((o, old, selected) -> {
            if (!selected) lab7Controller.pausePlayback();
        });
    }

    public void onWindowHidden() {
        lab7Controller.stopPlayback();
    }

    public void dispose() {
        lab7Controller.dispose();
    }
}
