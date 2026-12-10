package com.example.demo;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import java.io.File;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Checks actual FXML handlers and media playback, without changing the user's running window. */
public class LabsSmokeCheck {
    private static int checks;
    private static Map<String, Object> quiz;
    private static Parent lab7;
    private static Lab7Controller mediaController;
    private static OtherLabsController labsController;
    private static TabPane tabs;

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> { testQuiz(); testControls(); return null; });
            testPlayback(new File(args[0]));
            System.out.println("PASS: " + checks + " checks (FXML, quiz, context menu, date, colour, sliders, real MP4 playback)");
        } finally {
            fx(() -> { if (labsController != null) labsController.dispose(); return null; });
            Platform.exit();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
        System.out.println("PASS: " + message);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    private static void await(BooleanSupplier condition, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            if (fx(condition::getAsBoolean)) { check(true, message); return; }
            Thread.sleep(80);
        }
        throw new AssertionError("Timeout: " + message);
    }

    private static Button button(String id) { return (Button) quiz.get(id); }
    private static CheckBox box(String id) { return (CheckBox) quiz.get(id); }
    private static Label total() { return (Label) quiz.get("totalLabel"); }
    private static boolean score(int value) { return total().getText().contains(": " + value + " із 4."); }

    @SuppressWarnings("unchecked")
    private static void testQuiz() throws Exception {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("lab6-view.fxml"));
        new Scene(loader.load());
        quiz = loader.getNamespace();
        check(score(0), "initial quiz score is zero");
        button("btnCheckAll").fire();
        check(score(0), "empty answers earn no points");
        check(((Label)quiz.get("result2")).getText().startsWith("Неправильно"), "wrong answer feedback");
        box("checkConsistency").setSelected(true);
        box("checkFriendly").setSelected(true);
        box("checkFlexible").setSelected(true);
        button("btnCheck1").fire();
        check(score(1), "checkbox exact correct set earns one point");
        button("btnCheck1").fire();
        check(score(1), "rechecking cannot inflate score");
        box("checkComplex").setSelected(true);
        check(score(0), "changing a checked answer invalidates its score");
        button("btnCheck1").fire();
        check(score(0), "extra wrong checkbox prevents point");
        box("checkComplex").setSelected(false);
        ((ChoiceBox<String>)quiz.get("choiceAnswer")).setValue("Неправильно");
        ((ComboBox<String>)quiz.get("comboAnswer")).setValue("TableView");
        ((RadioButton)quiz.get("radioProperties")).setSelected(true);
        button("btnCheckAll").fire();
        check(score(4), "all four correct answers earn four points");
        ((RadioButton)quiz.get("radioControls")).setSelected(true);
        check(!((RadioButton)quiz.get("radioProperties")).isSelected(), "radio group allows only one selection");
        button("btnCheck4").fire();
        check(score(3), "wrong radio answer removes only its own point");
        ContextMenu menu = total().getContextMenu();
        check(menu != null && menu.getItems().size() == 2, "context menu exists");
        menu.getItems().get(1).fire();
        check(score(0), "context reset clears score");
        check(!box("checkConsistency").isSelected() && ((ToggleGroup)quiz.get("radioGroup")).getSelectedToggle() == null,
                "context reset clears checkbox and radio selection");
        check(((ChoiceBox<?>)quiz.get("choiceAnswer")).getValue() == null && ((ComboBox<?>)quiz.get("comboAnswer")).getValue() == null,
                "context reset clears dropdowns");
        menu.getItems().get(0).fire();
        check(total().getText().endsWith("Перевірено: 4 із 4."), "context check evaluates all questions");
        button("btnClearQuiz").fire();
        check(total().getText().endsWith("Перевірено: 0 із 4."), "reset button clears completed count");
    }

    private static void testControls() throws Exception {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("otherlab-view.fxml"));
        tabs = loader.load();
        new Scene(tabs);
        labsController = loader.getController();
        mediaController = (Lab7Controller) loader.getNamespace().get("lab7Controller");
        lab7 = (Parent) loader.getNamespace().get("lab7");
        check(tabs.getTabs().size() == 2 && mediaController != null, "both practicals and included controllers load");
        tabs.getSelectionModel().select(1);
        DatePicker picker = (DatePicker)lab7.lookup("#datePicker");
        picker.setValue(LocalDate.of(2026, 12, 8));
        picker.fireEvent(new ActionEvent());
        check(((Label)lab7.lookup("#dateLabel")).getText().contains("08.12.2026"), "DatePicker updates date label");
        picker.setValue(null);
        picker.fireEvent(new ActionEvent());
        check(((Label)lab7.lookup("#dateLabel")).getText().equals("Дату не вибрано"), "empty date is safe");
        ColorPicker color = (ColorPicker)lab7.lookup("#colorPicker");
        color.setValue(Color.RED);
        color.fireEvent(new ActionEvent());
        check(((Label)lab7.lookup("#previewLabel")).getTextFill().equals(Color.RED), "ColorPicker changes preview colour");
        check(((Label)lab7.lookup("#colorLabel")).getText().equals("#FF0000"), "colour hex label matches selection");
        ((Slider)lab7.lookup("#sizeSlider")).setValue(40);
        check(((Label)lab7.lookup("#previewLabel")).getFont().getSize() == 40, "Slider updates text font size");
        check(((Button)lab7.lookup("#playButton")).isDisabled(), "playback disabled before file selection");
    }

    private static MediaPlayer player() { return ((MediaView)lab7.lookup("#mediaView")).getMediaPlayer(); }
    private static void fire(String id) { ((Button)lab7.lookup("#" + id)).fire(); }

    private static void testPlayback(File file) throws Exception {
        fx(() -> { mediaController.loadMedia(file); return null; });
        await(() -> player() != null && player().getStatus() == MediaPlayer.Status.READY, "MP4 decoding reaches READY");
        fx(() -> {
            check(player().getMedia().getWidth() > 0, "video track has decoded dimensions");
            ((Slider)lab7.lookup("#volumeSlider")).setValue(0);
            check(player().getVolume() == 0, "volume slider updates player");
            fire("playButton");
            return null;
        });
        await(() -> player().getCurrentTime().toSeconds() > 0.4, "play button advances video time");
        fx(() -> { fire("pauseButton"); return null; });
        await(() -> player().getStatus() == MediaPlayer.Status.PAUSED, "pause button pauses playback");
        double pausedTime = fx(() -> player().getCurrentTime().toMillis());
        Thread.sleep(250);
        check(Math.abs(fx(() -> player().getCurrentTime().toMillis()) - pausedTime) < 150, "paused time remains stable");
        fx(() -> { fire("playButton"); return null; });
        await(() -> player().getStatus() == MediaPlayer.Status.PLAYING, "play resumes paused video");
        fx(() -> { tabs.getSelectionModel().select(0); return null; });
        await(() -> player().getStatus() == MediaPlayer.Status.PAUSED, "leaving media tab pauses playback");
        fx(() -> { tabs.getSelectionModel().select(1); fire("playButton"); return null; });
        await(() -> player().getStatus() == MediaPlayer.Status.PLAYING, "returning to media allows resume");
        fx(() -> { labsController.onWindowHidden(); return null; });
        await(() -> player().getStatus() == MediaPlayer.Status.STOPPED, "closing labs stops playback");
        await(() -> player().getCurrentTime().toSeconds() < 0.15, "stop resets playback position");
        fx(() -> { fire("playButton"); return null; });
        await(() -> ((Label)lab7.lookup("#mediaStatus")).getText().startsWith("Відтворення завершено"), "video reaches natural end");
        fx(() -> { fire("playButton"); return null; });
        await(() -> player().getCurrentTime().toSeconds() > 0.1 && player().getCurrentTime().toSeconds() < 2,
                "play restarts video after natural end");
        MediaPlayer previous = fx(LabsSmokeCheck::player);
        fx(() -> { mediaController.loadMedia(file); return null; });
        await(() -> player() != null && player().getStatus() == MediaPlayer.Status.READY, "replacement file becomes ready");
        check(previous.getStatus() == MediaPlayer.Status.DISPOSED, "replacement disposes previous player");
    }
}
