package com.example.demo;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import java.io.IOException;

public class HelloApplication extends Application {
    private HelloController mainController;
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 930, 535);
        mainController = fxmlLoader.getController();
        mainController.setNewStage(stage);
        stage.setTitle("Адресна книга");
        for (String icon : new String[]{"notebook-icon-16.png", "notebook-icon-32.png",
                "notebook-icon-64.png", "notebook-logo.png"}) {
            stage.getIcons().add(new Image(getClass().getResource("Image/" + icon).toExternalForm()));
        }
        stage.setScene(scene);
        stage.setMinWidth(730);
        stage.setMinHeight(420);
        stage.show();
        mainController.loadContacts();
    }

    @Override
    public void stop() {
        if (mainController != null) mainController.dispose();
    }
}
