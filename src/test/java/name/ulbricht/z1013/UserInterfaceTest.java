package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.z1013.dialog.SettingsDialog;
import name.ulbricht.z1013.machine.Program;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.settings.KeyboardMode;
import name.ulbricht.z1013.settings.Settings;

/// Builds the window without a display: every part finds its texts and styles, and the keys reach the Z1013.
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
        });
    }

    @Test
    void underscoresInFileNamesAreShown(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("my_tape_1.z80"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = scene(app);
            app.tapeDeck().insertInput(tape);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            assertTrue(scene.getRoot().lookupAll(".menu-button .label").stream()
                    .anyMatch(label -> ((Label) label).getText().contains("my_tape_1.z80")
                            && !((Label) label).isMnemonicParsing()));
        });
    }

    @Test
    void functionKeysControlTheComputer() throws Exception {
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = scene(app);
            final var cpu = app.computer().cpu();
            app.computer().run(ONE_SECOND);
            final var cycles = cpu.cycles();
            press(scene, KeyCode.F10);
            assertEquals(cycles, cpu.cycles(), "steps only while paused");
            press(scene, KeyCode.F5);
            // The key repeats while it is down: no second change
            press(scene, KeyCode.F5);
            press(scene, KeyCode.F10);
            assertTrue(cpu.cycles() > cycles);
            pressWithControl(scene, KeyCode.R);
            assertEquals(Z1013.MONITOR, cpu.pc());
        });
    }

    @Test
    void keysGoToTheZ1013UnlessATextFieldHasTheFocus() throws Exception {
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = scene(app);
            final var keyboard = app.computer().keyboard();
            final var field = new TextField();
            ((BorderPane) scene.getRoot()).setLeft(field);
            field.requestFocus();
            type(scene, "a");
            press(scene, KeyCode.ENTER);
            assertFalse(keyboard.typing());
            ((BorderPane) scene.getRoot()).getCenter().requestFocus();
            type(scene, "a");
            assertTrue(keyboard.typing());
        });
    }

    @Test
    void keyPositionsHoldTheKeysOfTheZ1013() throws Exception {
        new Settings(Settings.DEFAULTS.ramSize(), Settings.DEFAULTS.clockRate(), KeyboardMode.POSITIONS,
                Settings.DEFAULTS.view(), Settings.DEFAULTS.image(), Settings.DEFAULTS.sound())
                .save(Preferences.userRoot().node("name/ulbricht/z1013/settings"));
        JavaFx.run(() -> {
            final var app = new Z1013App();
            final var scene = scene(app);
            final var keyboard = app.computer().keyboard();
            press(scene, KeyCode.A);
            type(scene, "a");
            assertEquals(List.of(1), keyboard.pressedKeys());
            assertFalse(keyboard.typing());
            release(scene, KeyCode.A);
            // Down until the monitor has read it
            app.computer().run(ONE_SECOND * 2);
            assertEquals(List.of(), keyboard.pressedKeys());
        });
    }

    private static Scene scene(final Z1013App app) {
        return app.scene(app.root(), 1000, 800);
    }

    private static void press(final Scene scene, final KeyCode code) {
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    private static void pressWithControl(final Scene scene, final KeyCode code) {
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false));
    }

    private static void release(final Scene scene, final KeyCode code) {
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }

    private static void type(final Scene scene, final String character) {
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_TYPED, character, "", KeyCode.UNDEFINED, false, false, false,
                false));
    }
}
