package name.ulbricht.z1013.files;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

import name.ulbricht.z1013.ui.Dialogs;

/// The files the user chooses: the file dialogs, reading and writing. Errors are shown to the user.
public final class UserFiles {

    private final Folders folders;
    private final Dialogs dialogs;

    /// Creates the access to the files.
    ///
    /// @param folders the folder where the file dialogs open
    /// @param dialogs the dialogs of the main window
    public UserFiles(final Folders folders, final Dialogs dialogs) {
        this.folders = folders;
        this.dialogs = dialogs;
    }

    /// Returns the files that hold programs.
    ///
    /// @return the filters for the file dialogs
    ExtensionFilter[] programs() {
        return new ExtensionFilter[] {filter("program.files", "*.z80"), filter("program.rawFiles", "*.bin"),
            filter("program.allFiles", "*.*")};
    }

    /// Returns the files that can be used as a tape: programs, memory images and WAV recordings of the tape signal.
    ///
    /// @return the filters for the file dialogs
    ExtensionFilter[] tapes() {
        return new ExtensionFilter[] {filter("program.files", "*.z80"), filter("program.rawFiles", "*.bin"),
            filter("tape.waves", "*.wav"), filter("program.allFiles", "*.*")};
    }

    /// Returns the files that hold pictures of the screen.
    ///
    /// @return the filters for the file dialogs
    public ExtensionFilter[] pictures() {
        return new ExtensionFilter[] {filter("screenshot.files", "*.png")};
    }

    /// Lets the user choose a file to read.
    ///
    /// @param title the title of the dialog
    /// @param filters the files to offer
    /// @return the file, empty if the dialog was cancelled
    Optional<Path> chooseToRead(final String title, final ExtensionFilter... filters) {
        return path(chooser(title, filters).showOpenDialog(this.dialogs.owner()));
    }

    /// Lets the user choose a file to write.
    ///
    /// @param title the title of the dialog
    /// @param filters the files to offer
    /// @return the file, empty if the dialog was cancelled
    Optional<Path> chooseToWrite(final String title, final ExtensionFilter... filters) {
        return path(chooser(title, filters).showSaveDialog(this.dialogs.owner()));
    }

    /// Lets the user choose a file to write and suggests its name.
    ///
    /// @param title the title of the dialog
    /// @param name the name suggested
    /// @param filters the files to offer
    /// @return the file, empty if the dialog was cancelled
    public Optional<Path> chooseToWriteAs(final String title, final String name, final ExtensionFilter... filters) {
        final var chooser = chooser(title, filters);
        chooser.setInitialFileName(name);
        return path(chooser.showSaveDialog(this.dialogs.owner()));
    }

    /// Reads a file.
    ///
    /// @param file the file
    /// @return its content, empty if it cannot be read
    Optional<byte[]> read(final Path file) {
        try {
            final var bytes = Files.readAllBytes(file);
            this.folders.used(file);
            return Optional.of(bytes);
        } catch (final IOException e) {
            showReadError(file, e);
            return Optional.empty();
        }
    }

    /// Writes a file; what it contained before is replaced.
    ///
    /// @param file the file
    /// @param bytes the new content
    /// @return `false` if the file cannot be written
    public boolean write(final Path file, final byte[] bytes) {
        return writeWith(file, bytes);
    }

    /// Adds bytes at the end of a file.
    ///
    /// @param file the file
    /// @param bytes the bytes to add
    /// @return `false` if the file cannot be written
    boolean append(final Path file, final byte[] bytes) {
        return writeWith(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /// Shows that a file cannot be read.
    ///
    /// @param file the file
    /// @param cause the reason
    void showReadError(final Path file, final Exception cause) {
        this.dialogs.showError(String.format(this.dialogs.text("error.read"), file, cause.getMessage()));
    }

    /// Shows that a file cannot be written.
    ///
    /// @param file the file
    /// @param cause the reason
    void showWriteError(final Path file, final Exception cause) {
        this.dialogs.showError(String.format(this.dialogs.text("error.write"), file, cause.getMessage()));
    }

    private boolean writeWith(final Path file, final byte[] bytes, final OpenOption... options) {
        try {
            Files.write(file, bytes, options);
            this.folders.used(file);
            return true;
        } catch (final IOException e) {
            showWriteError(file, e);
            return false;
        }
    }

    private FileChooser chooser(final String title, final ExtensionFilter... filters) {
        final var chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().addAll(filters);
        this.folders.initial().ifPresent(folder -> chooser.setInitialDirectory(folder.toFile()));
        return chooser;
    }

    private ExtensionFilter filter(final String key, final String pattern) {
        return new ExtensionFilter(this.dialogs.text(key), pattern);
    }

    private static Optional<Path> path(final File file) {
        return Optional.ofNullable(file).map(File::toPath);
    }
}
