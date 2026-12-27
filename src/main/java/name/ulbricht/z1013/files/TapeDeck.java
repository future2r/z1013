package name.ulbricht.z1013.files;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;

import name.ulbricht.z1013.machine.Cassette;
import name.ulbricht.z1013.machine.Wave;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.ui.Dialogs;
import name.ulbricht.z1013.ui.Icons;

/// The files used as tapes for the monitor commands `L` and `S`, and the menu to insert and to eject them.
///
/// A WAV file holds the signal of the tape, for the monitor's own routines and programs with tape
/// routines of their own; other files hold the blocks that the traps of `L` and `S` copy.
public final class TapeDeck {

    private static final double PERCENT = 100;

    private final Z1013 computer;
    private final UserFiles files;
    private final Dialogs dialogs;
    private final MenuButton menu = new MenuButton();
    // The files inserted, null without one
    private Path input;
    private Path output;

    /// Creates the tape deck without tapes.
    ///
    /// @param computer the Z1013
    /// @param files the files the user chooses
    /// @param dialogs the dialogs of the main window
    public TapeDeck(final Z1013 computer, final UserFiles files, final Dialogs dialogs) {
        this.computer = computer;
        this.files = files;
        this.dialogs = dialogs;
        this.menu.getItems().setAll(item("tape.input", this::chooseInput), item("tape.output", this::chooseOutput),
                new SeparatorMenuItem(), item("tape.rewind", this::rewind), item("tape.eject", this::eject));
        // An underscore in a file name marks no key
        this.menu.setMnemonicParsing(false);
        this.menu.setGraphic(Icons.TAPE.create());
        this.menu.setTooltip(new Tooltip(text("tape")));
        this.menu.setFocusTraversable(false);
        showState();
    }

    /// Returns the menu, which also names the tapes inserted.
    ///
    /// @return the menu button for the toolbar
    public MenuButton menu() {
        return this.menu;
    }

    /// Inserts a tape for `L`, at its beginning. When the file cannot be read, the tape inserted
    /// before stays.
    ///
    /// @param file the file
    public void insertInput(final Path file) {
        final var bytes = this.files.read(file);
        if (bytes.isEmpty()) {
            return;
        }
        if (isWave(file)) {
            final Wave wave;
            try {
                wave = Wave.read(bytes.get());
            } catch (final IllegalArgumentException e) {
                this.files.showReadError(file, e);
                return;
            }
            ejectInput();
            this.computer.cassette().play(wave, now());
        } else {
            ejectInput();
            this.computer.tape().setInput(bytes.get());
        }
        this.input = file;
        showState();
    }

    /// Takes out the tape for `L`.
    void ejectInput() {
        this.computer.cassette().stopPlaying();
        this.computer.tape().setInput(null);
        this.input = null;
        showState();
    }

    /// Inserts a tape for `S`; what is saved is added to the file. A recording made before has to be
    /// finished first ([#finishRecording]).
    ///
    /// @param file the file
    void insertOutput(final Path file) {
        ejectOutput();
        if (isWave(file)) {
            this.computer.cassette().record(now());
        } else {
            this.computer.tape().setOutput(bytes -> {
                if (!this.files.append(file, bytes)) {
                    ejectOutput();
                }
            });
        }
        this.output = file;
        showState();
    }

    private void ejectOutput() {
        this.computer.cassette().stopRecording();
        this.computer.tape().setOutput(null);
        this.output = null;
        showState();
    }

    /// Saves the recording before its tape is taken out or the window closes. When the file cannot be
    /// written, the user chooses whether to discard the recording.
    ///
    /// @return `false` if the recording is neither saved nor discarded, so that its tape has to stay
    public boolean finishRecording() {
        try {
            saveRecording();
            return true;
        } catch (final IOException e) {
            final var discard = new ButtonType(text("tape.discard"), ButtonBar.ButtonData.NO);
            final var keep = new ButtonType(text("tape.keep"), ButtonBar.ButtonData.CANCEL_CLOSE);
            final var alert = this.dialogs.alert(Alert.AlertType.WARNING, text("error.title"),
                    String.format(text("tape.unsaved"), this.output, e.getMessage()), discard, keep);
            if (alert.showAndWait().orElse(keep) == keep) {
                return false;
            }
            this.computer.cassette().saved();
            return true;
        }
    }

    /// Saves a recording that has come to rest and shows how far the tape has played.
    public void update() {
        if (this.computer.cassette().restingUnsaved(now())) {
            try {
                saveRecording();
            } catch (final IOException e) {
                this.files.showWriteError(this.output, e);
            }
        }
        if (this.input != null && isWave(this.input)) {
            showState();
        }
    }

    private void chooseInput() {
        this.files.chooseToRead(text("tape.input"), this.files.tapes()).ifPresent(this::insertInput);
    }

    private void chooseOutput() {
        final var file = this.files.chooseToWrite(text("tape.output"), this.files.tapes());
        // The recording of the last tape first: it may go into the same file
        if (file.isEmpty() || !finishRecording()) {
            return;
        }
        // A new tape: the file starts empty, each S appends to it
        final var empty = isWave(file.get()) ? Wave.write(new byte[0], Cassette.RECORD_RATE) : new byte[0];
        if (this.files.write(file.get(), empty)) {
            insertOutput(file.get());
        }
    }

    private void rewind() {
        if (this.input != null) {
            insertInput(this.input);
        }
    }

    private void eject() {
        if (finishRecording()) {
            ejectInput();
            ejectOutput();
        }
    }

    // Writes the recording made so far into its WAV file, whole. After an error it is kept and goes into
    // the file with the next change, or when the tape is taken out
    private void saveRecording() throws IOException {
        final var cassette = this.computer.cassette();
        if (cassette.unsaved()) {
            Files.write(this.output, cassette.wav(now()));
            cassette.saved();
        }
    }

    private void showState() {
        final var outputName = this.output == null ? text("tape.none") : this.output.getFileName();
        this.menu.setText(String.format(text("tape.state"), inputState(), outputName));
    }

    private String inputState() {
        if (this.input == null) {
            return text("tape.none");
        }
        final var name = this.input.getFileName().toString();
        final var progress = this.computer.cassette().progress(now());
        return progress < 0 ? name : String.format(text("tape.playing"), name, progress * PERCENT);
    }

    private long now() {
        return this.computer.cpu().cycles();
    }

    private MenuItem item(final String key, final Runnable action) {
        final var item = new MenuItem(text(key));
        item.setOnAction(_ -> action.run());
        return item;
    }

    private static boolean isWave(final Path file) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav");
    }

    private String text(final String key) {
        return this.dialogs.text(key);
    }
}
