package name.ulbricht.z1013.files;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.prefs.Preferences;

/// The folder where the file dialogs open: the folder of the file last read or written, kept for
/// the next start, or the [Examples] as long as no file has been used or the folder is gone.
public final class Folders {

    private static final String LAST = "last";

    private final Preferences node;
    private final Optional<Path> examples;

    /// Creates the folders.
    ///
    /// @param node the preferences node that keeps the last folder
    /// @param examples the examples folder, if there is one
    public Folders(final Preferences node, final Optional<Path> examples) {
        this.node = node;
        this.examples = examples;
    }

    /// Returns the folder to open the file dialogs in.
    ///
    /// @return the last folder if it still exists, else the examples folder; empty if neither exists
    public Optional<Path> initial() {
        final var last = this.node.get(LAST, null);
        if (last != null) {
            try {
                final var folder = Path.of(last);
                if (Files.isDirectory(folder)) {
                    return Optional.of(folder);
                }
            } catch (final InvalidPathException e) {
                // A folder kept on another system: fall back to the examples
            }
        }
        return this.examples.filter(Files::isDirectory);
    }

    /// Keeps the folder of a file read or written.
    ///
    /// @param file the file
    public void used(final Path file) {
        final var folder = file.toAbsolutePath().getParent();
        if (folder != null) {
            this.node.put(LAST, folder.toString());
        }
    }
}
