package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Window;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// Builds the user interface without a display: every part finds its texts and styles.
final class UserInterfaceTest {

    // At 2 MHz
    private static final long ONE_SECOND = 2_000_000;

    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");

    @BeforeAll
    static void startPlatform() {
        JavaFx.startHeadless();
    }

    @BeforeEach
    void defaultSettings() {
        InMemoryPreferencesFactory.reset();
    }

    @Test
    void windowAndSettingsDialogAreBuilt() throws Exception {
        JavaFx.run(() -> {
            final var root = new Z1013App().root();
            assertEquals(4, root.getChildren().size());
            final var dialog = new SettingsDialog(Settings.DEFAULTS, this.messages);
            final var apply = dialog.getDialogPane().getButtonTypes().getLast();
            assertEquals(Settings.DEFAULTS, dialog.getResultConverter().call(apply));
            return null;
        });
    }

    @Test
    void aboutDialogShowsTheFacts() throws Exception {
        JavaFx.run(() -> {
            final var about = new About("Version 9.8.7", "27+1", "27.0.1", "Testix 1.0 (z80)");
            final var dialog = new AboutDialog(about, this.messages);
            final var pane = dialog.getDialogPane();
            assertEquals(this.messages.getString("about.title"), dialog.getTitle());
            final var texts = pane.lookupAll(".label").stream().map(node -> ((Label) node).getText()).toList();
            assertTrue(texts.containsAll(List.of(this.messages.getString("app.title"), "Version 9.8.7",
                    this.messages.getString("about.description"), "27+1", "27.0.1", "Testix 1.0 (z80)")),
                    texts::toString);
            final var icon = (ImageView) pane.lookup(".image-view");
            assertEquals(AboutDialog.ICON_SIZE, icon.getImage().getWidth());
            final var close = pane.getButtonTypes().getFirst();
            assertEquals(1, pane.getButtonTypes().size());
            assertEquals(this.messages.getString("about.close"), close.getText());
            assertEquals(ButtonBar.ButtonData.CANCEL_CLOSE, close.getButtonData());
            return null;
        });
    }

    @Test
    void addressErrorGoesWhenThePanelFollowsThePc() throws Exception {
        JavaFx.run(() -> {
            final var memory = new MemoryPanel(new Z1013(RamSize.SIXTEEN_KB), this.messages);
            memory.goTo("XYZ");
            assertEquals(this.messages.getString("memory.invalid"), memory.info());
            memory.follow().fire();
            assertNotEquals(this.messages.getString("memory.invalid"), memory.info());
            return null;
        });
    }

    @Test
    void tapeStaysWhenTheNextOneCannotBeRead(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("tape.z80"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            final var app = new Z1013App();
            app.insertTapeInput(tape);
            app.insertTapeInput(directory.resolve("missing.z80"));
            assertTrue(app.computer().tape().playing());
            app.insertTapeInput(null);
            assertEquals(0, app.computer().tape().remaining());
            return null;
        });
    }

    @Test
    void tapeStaysWhenTheNextOneIsNoRecording(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("tape.z80"), new byte[2 * Program.BLOCK]);
        final var broken = Files.write(directory.resolve("broken.wav"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            final var app = new Z1013App();
            app.insertTapeInput(tape);
            app.insertTapeInput(broken);
            assertEquals(2 * Program.BLOCK, app.computer().tape().remaining());
            return null;
        });
    }

    @Test
    void underscoresInFileNamesAreShown(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("my_tape_1.z80"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = app.scene(app.root(), 1000, 800);
            app.insertTapeInput(tape);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            assertTrue(scene.getRoot().lookupAll(".menu-button .label").stream()
                    .anyMatch(label -> ((Label) label).getText().contains("my_tape_1.z80")
                            && !((Label) label).isMnemonicParsing()));
            return null;
        });
    }

    @Test
    void recordingThatCannotBeSavedIsKeptOrDiscarded(@TempDir final Path directory) throws Exception {
        // A directory that is missing: writing fails
        final var tape = directory.resolve("missing").resolve("tape.wav");
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var cassette = app.computer().cassette();
            app.insertTapeOutput(tape);
            cassette.output(0, false);
            cassette.output(1000, true);
            assertTrue(cassette.unsaved());
            answer("tape.keep");
            assertFalse(app.finishRecording());
            assertTrue(cassette.unsaved());
            answer("tape.discard");
            assertTrue(app.finishRecording());
            assertFalse(cassette.unsaved());
            // With the directory back, nothing is asked
            cassette.output(2000, false);
            Files.createDirectory(tape.getParent());
            assertTrue(app.finishRecording());
            assertTrue(Files.size(tape) > 0);
            return null;
        });
    }

    @Test
    void blocksAreAppendedToATapeFile(@TempDir final Path directory) throws Exception {
        final var tape = directory.resolve("tape.z80");
        JavaFx.run(() -> {
            final var app = new Z1013App();
            app.insertTapeOutput(tape);
            app.computer().run(ONE_SECOND);
            app.computer().keyboard().type("S 0100 013F\r");
            app.computer().run(ONE_SECOND * 3);
            assertEquals(2 * Program.BLOCK, Files.size(tape));
            app.computer().keyboard().type("S 0100 013F\r");
            app.computer().run(ONE_SECOND * 3);
            assertEquals(4 * Program.BLOCK, Files.size(tape));
            return null;
        });
    }

    @Test
    void functionKeysControlTheComputer() throws Exception {
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = app.scene(app.root(), 1000, 800);
            final var cpu = app.computer().cpu();
            app.computer().run(ONE_SECOND);
            final var cycles = cpu.cycles();
            press(scene, KeyCode.F10, false);
            assertEquals(cycles, cpu.cycles(), "steps only while paused");
            press(scene, KeyCode.F5, false);
            // The key repeats while it is down: no second change
            press(scene, KeyCode.F5, false);
            press(scene, KeyCode.F10, false);
            assertTrue(cpu.cycles() > cycles);
            press(scene, KeyCode.R, true);
            assertEquals(Z1013.MONITOR, cpu.pc());
            return null;
        });
    }

    @Test
    void keysGoToTheZ1013UnlessATextFieldHasTheFocus() throws Exception {
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = app.scene(app.root(), 1000, 800);
            final var keyboard = app.computer().keyboard();
            final var field = new TextField();
            ((BorderPane) scene.getRoot()).setLeft(field);
            field.requestFocus();
            type(scene, "a");
            press(scene, KeyCode.ENTER, false);
            assertFalse(keyboard.typing());
            ((BorderPane) scene.getRoot()).getCenter().requestFocus();
            type(scene, "a");
            assertTrue(keyboard.typing());
            return null;
        });
    }

    @Test
    void keyPositionsHoldTheKeysOfTheZ1013() throws Exception {
        new Settings(RamSize.SIXTEEN_KB, ClockRate.TWO_MHZ, KeyboardMode.POSITIONS, true, true, false, Phosphor.WHITE,
                Scaling.SMOOTH, false, false, true, 50)
                .save(Preferences.userRoot().node("name/ulbricht/z1013/settings"));
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = app.scene(app.root(), 1000, 800);
            final var keyboard = app.computer().keyboard();
            press(scene, KeyCode.A, false);
            type(scene, "a");
            assertEquals(List.of(1), keyboard.pressedKeys());
            assertFalse(keyboard.typing());
            Event.fireEvent(scene, key(KeyEvent.KEY_RELEASED, "", KeyCode.A, false));
            // Down until the monitor has read it
            app.computer().run(ONE_SECOND * 2);
            assertEquals(List.of(), keyboard.pressedKeys());
            return null;
        });
    }

    @Test
    void clicksStrikeKeysInTheLayerSelected() throws Exception {
        JavaFx.run(() -> {
            final var keyboard = new Keyboard(_ -> 0);
            final var view = new KeyboardView(keyboard, this.messages);
            view.click(Keyboard.S1);
            assertEquals(List.of(1, Keyboard.S1), struck(view, keyboard, 1));
            // The fourth row has no layers
            assertEquals(List.of(Keyboard.ENTER), struck(view, keyboard, Keyboard.ENTER));
            view.click(Keyboard.S1);
            assertEquals(List.of(1), struck(view, keyboard, 1));
            return null;
        });
    }

    // Clicks the button with a text in the dialog shown next
    private void answer(final String key) {
        Platform.runLater(() -> {
            for (final var window : List.copyOf(Window.getWindows())) {
                for (final var node : window.getScene().getRoot().lookupAll(".button")) {
                    if (node instanceof final Button button
                            && button.getText().equals(this.messages.getString(key))) {
                        button.fire();
                    }
                }
            }
        });
    }

    // Clicks a key and returns the keys of its stroke
    private static List<Integer> struck(final KeyboardView view, final Keyboard keyboard, final int key) {
        view.click(key);
        List<Integer> keys = List.of();
        while (keyboard.typing()) {
            keyboard.tick(10_000);
            if (keyboard.pressedKeys().size() > keys.size()) {
                keys = keyboard.pressedKeys();
            }
        }
        return keys;
    }

    private static void press(final Scene scene, final KeyCode code, final boolean control) {
        Event.fireEvent(scene, key(KeyEvent.KEY_PRESSED, "", code, control));
    }

    private static void type(final Scene scene, final String character) {
        Event.fireEvent(scene, key(KeyEvent.KEY_TYPED, character, KeyCode.UNDEFINED, false));
    }

    private static KeyEvent key(final EventType<KeyEvent> type, final String character, final KeyCode code,
            final boolean control) {
        return new KeyEvent(type, character, "", code, false, control, false, false);
    }
}
