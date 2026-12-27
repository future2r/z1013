package name.ulbricht.z1013.files;

import static name.ulbricht.z1013.machine.Computers.ONE_SECOND;
import static name.ulbricht.z1013.machine.Computers.type;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.stage.Window;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.z1013.InMemoryPreferencesFactory;
import name.ulbricht.z1013.JavaFx;
import name.ulbricht.z1013.machine.Program;
import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.ui.Dialogs;

final class TapeDeckTest {

    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);
    private TapeDeck deck;

    @BeforeAll
    static void startPlatform() {
        JavaFx.startHeadless();
    }

    @BeforeEach
    void createDeck() throws Exception {
        InMemoryPreferencesFactory.reset();
        final var folders = new Folders(Preferences.userRoot().node("name/ulbricht/z1013/files"), Optional.empty());
        JavaFx.run(() -> {
            final var dialogs = new Dialogs(this.messages);
            this.deck = new TapeDeck(this.computer, new UserFiles(folders, dialogs), dialogs);
        });
    }

    @Test
    void tapeStaysWhenTheNextOneCannotBeRead(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("tape.z80"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            this.deck.insertInput(tape);
            this.deck.insertInput(directory.resolve("missing.z80"));
            assertTrue(this.computer.tape().playing());
            this.deck.ejectInput();
            assertEquals(0, this.computer.tape().remaining());
        });
    }

    @Test
    void tapeStaysWhenTheNextOneIsNoRecording(@TempDir final Path directory) throws Exception {
        final var tape = Files.write(directory.resolve("tape.z80"), new byte[2 * Program.BLOCK]);
        final var broken = Files.write(directory.resolve("broken.wav"), new byte[Program.BLOCK]);
        JavaFx.run(() -> {
            this.deck.insertInput(tape);
            this.deck.insertInput(broken);
            assertEquals(2 * Program.BLOCK, this.computer.tape().remaining());
        });
    }

    @Test
    void recordingThatCannotBeSavedIsKeptOrDiscarded(@TempDir final Path directory) throws Exception {
        // A directory that is missing: writing fails
        final var tape = directory.resolve("missing").resolve("tape.wav");
        JavaFx.run(() -> {
            final var cassette = this.computer.cassette();
            this.deck.insertOutput(tape);
            cassette.output(0, false);
            cassette.output(1000, true);
            assertTrue(cassette.unsaved());
            answer("tape.keep");
            assertFalse(this.deck.finishRecording());
            assertTrue(cassette.unsaved());
            answer("tape.discard");
            assertTrue(this.deck.finishRecording());
            assertFalse(cassette.unsaved());
            // With the directory back, nothing is asked
            cassette.output(2000, false);
            Files.createDirectory(tape.getParent());
            assertTrue(this.deck.finishRecording());
            assertTrue(Files.size(tape) > 0);
        });
    }

    @Test
    void blocksAreAppendedToATapeFile(@TempDir final Path directory) throws Exception {
        final var tape = directory.resolve("tape.z80");
        JavaFx.run(() -> {
            this.deck.insertOutput(tape);
            this.computer.run(ONE_SECOND);
            type(this.computer, "S 0100 013F\r");
            this.computer.run(ONE_SECOND * 3);
            assertEquals(2 * Program.BLOCK, Files.size(tape));
            type(this.computer, "S 0100 013F\r");
            this.computer.run(ONE_SECOND * 3);
            assertEquals(4 * Program.BLOCK, Files.size(tape));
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
}
