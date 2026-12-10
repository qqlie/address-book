package com.example.demo;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Lab7Controller {
    @FXML private DatePicker datePicker;
    @FXML private Label dateLabel;
    @FXML private ColorPicker colorPicker;
    @FXML private Label colorLabel;
    @FXML private Slider sizeSlider;
    @FXML private Label sizeLabel;
    @FXML private Label previewLabel;
    @FXML private MediaView mediaView;
    @FXML private StackPane mediaPane;
    @FXML private Label mediaPlaceholder;
    @FXML private Label fileLabel;
    @FXML private Label mediaStatus;
    @FXML private Label timeLabel;
    @FXML private Slider volumeSlider;
    @FXML private Label volumeLabel;
    @FXML private Button playButton;
    @FXML private Button pauseButton;
    @FXML private Button stopButton;

    private MediaPlayer player;
    private File lastDirectory;
    private boolean atEnd;
    private boolean failed;

    @FXML
    private void initialize() {
        colorPicker.setValue(Color.web("#236148"));
        previewLabel.textFillProperty().bind(colorPicker.valueProperty());
        onColorChanged();
        updateTextSize();
        sizeSlider.valueProperty().addListener((o, old, value) -> updateTextSize());
        volumeSlider.valueProperty().addListener((o, old, value) -> {
            volumeLabel.setText(Math.round(value.doubleValue()) + "%");
            if (player != null) player.setVolume(value.doubleValue() / 100);
        });
        mediaView.fitWidthProperty().bind(mediaPane.widthProperty().subtract(16));
        mediaView.fitHeightProperty().bind(mediaPane.heightProperty().subtract(16));
    }

    @FXML
    private void onDateChanged() {
        LocalDate date = datePicker.getValue();
        dateLabel.setText(date == null ? "Дату не вибрано"
                : "Обрана дата: " + date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
    }

    @FXML
    private void onColorChanged() {
        Color color = colorPicker.getValue();
        colorLabel.setText(String.format(Locale.ROOT, "#%02X%02X%02X",
                Math.round(color.getRed() * 255), Math.round(color.getGreen() * 255),
                Math.round(color.getBlue() * 255)));
    }

    private void updateTextSize() {
        int size = (int) Math.round(sizeSlider.getValue());
        previewLabel.setFont(Font.font(size));
        sizeLabel.setText("Розмір: " + size + " px");
    }

    @FXML
    private void onOpenFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Відкрити відео або аудіо");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Медіафайли", "*.mp4", "*.m4v", "*.mp3", "*.wav", "*.aif", "*.aiff"),
                new FileChooser.ExtensionFilter("Відео MP4", "*.mp4", "*.m4v"),
                new FileChooser.ExtensionFilter("Аудіо", "*.mp3", "*.wav", "*.aif", "*.aiff"));
        if (lastDirectory != null && lastDirectory.isDirectory()) chooser.setInitialDirectory(lastDirectory);
        File file = chooser.showOpenDialog(mediaView.getScene().getWindow());
        // Скасування діалогу залишає попередній файл у плеєрі.
        if (file != null) loadMedia(file);
    }

    void loadMedia(File file) {
        dispose();
        failed = false;
        atEnd = false;
        lastDirectory = file.getParentFile();
        fileLabel.setText(file.getName());
        fileLabel.setTooltip(new Tooltip(file.getAbsolutePath()));
        timeLabel.setText("00:00 / 00:00");
        mediaStatus.setText("Завантаження…");
        mediaPlaceholder.setText("Завантаження…");
        mediaPlaceholder.setVisible(true);
        try {
            Media media = new Media(file.toURI().toString());
            MediaPlayer nextPlayer = new MediaPlayer(media);
            player = nextPlayer;
            mediaView.setMediaPlayer(player);
            player.setVolume(volumeSlider.getValue() / 100);
            media.setOnError(() -> mediaError(nextPlayer));
            player.setOnError(() -> mediaError(nextPlayer));
            player.setOnReady(() -> {
                if (player != nextPlayer || failed) return;
                setControlsDisabled(false);
                mediaPlaceholder.setText("Аудіофайл — натисніть «Відтворити»");
                mediaPlaceholder.setVisible(media.getWidth() == 0);
                mediaStatus.setText("Файл готовий до відтворення.");
                updateTime();
            });
            player.currentTimeProperty().addListener((o, old, time) -> updateTime());
            player.setOnPlaying(() -> mediaStatus.setText("Відтворення"));
            player.setOnPaused(() -> mediaStatus.setText("Пауза"));
            player.setOnStopped(() -> {
                atEnd = false;
                mediaStatus.setText("Зупинено");
                updateTime();
            });
            player.setOnEndOfMedia(() -> {
                atEnd = true;
                mediaStatus.setText("Відтворення завершено. Можна запустити знову.");
            });
        } catch (RuntimeException exception) {
            mediaError(player);
        }
    }

    private void mediaError(MediaPlayer source) {
        if (source != player || failed) return;
        failed = true;
        dispose();
        mediaPlaceholder.setText("Не вдалося відкрити файл");
        mediaPlaceholder.setVisible(true);
        mediaStatus.setText("Оберіть інший файл: MP4 (H.264/AAC), MP3 або WAV.");
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Помилка відтворення");
        alert.setHeaderText("Не вдалося відкрити медіафайл");
        alert.setContentText("Файл пошкоджений або його формат не підтримується. Оберіть інший файл.");
        if (mediaView.getScene() != null) alert.initOwner(mediaView.getScene().getWindow());
        alert.getDialogPane().getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        alert.show();
    }

    @FXML
    private void onPlay() {
        if (player == null || playButton.isDisabled()) return;
        if (atEnd) {
            player.seek(Duration.ZERO);
            atEnd = false;
        }
        player.play();
    }

    @FXML
    private void onPause() { pausePlayback(); }

    @FXML
    private void onStop() { stopPlayback(); }

    public void pausePlayback() {
        if (player != null && player.getStatus() == MediaPlayer.Status.PLAYING) player.pause();
    }

    public void stopPlayback() {
        if (player != null && !stopButton.isDisabled()) player.stop();
    }

    public void dispose() {
        if (player != null) {
            MediaPlayer oldPlayer = player;
            player = null;
            oldPlayer.setOnReady(null);
            oldPlayer.setOnPlaying(null);
            oldPlayer.setOnPaused(null);
            oldPlayer.setOnStopped(null);
            oldPlayer.setOnEndOfMedia(null);
            oldPlayer.setOnError(null);
            oldPlayer.getMedia().setOnError(null);
            oldPlayer.dispose();
        }
        mediaView.setMediaPlayer(null);
        setControlsDisabled(true);
    }

    private void setControlsDisabled(boolean disabled) {
        playButton.setDisable(disabled);
        pauseButton.setDisable(disabled);
        stopButton.setDisable(disabled);
    }

    private void updateTime() {
        if (player != null) timeLabel.setText(formatTime(player.getCurrentTime()) + " / " + formatTime(player.getTotalDuration()));
    }

    private String formatTime(Duration duration) {
        if (duration == null || duration.isUnknown() || duration.isIndefinite()) return "00:00";
        long seconds = Math.max(0, (long) duration.toSeconds());
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }
}
