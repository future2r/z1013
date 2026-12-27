package name.ulbricht.z1013.files;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Optional;

/// The folder `examples` with the example programs delivered with the application, where the
/// file dialogs open until another folder is chosen.
///
/// jpackage puts it next to the executable on Windows, into `lib` on Linux and into `Contents` on
/// macOS; started from the project (`mvnw exec:exec`), it is the folder `examples` there.
public final class Examples {

    /// The name of the folder.
    public static final String FOLDER = "examples";

    private static final String APP_PATH = "jpackage.app-path";

    private Examples() {
    }

    /// Finds the folder for the running application.
    ///
    /// @return the folder, or empty if there is none
    public static Optional<Path> directory() {
        final var app = System.getProperty(APP_PATH);
        return directory(app == null ? null : Path.of(app), Path.of("").toAbsolutePath());
    }

    /// Finds the folder.
    ///
    /// @param executable the executable made by jpackage, or `null` when started otherwise
    /// @param workingDirectory the working directory
    /// @return the first folder found, or empty if there is none
    public static Optional<Path> directory(final Path executable, final Path workingDirectory) {
        final var candidates = new ArrayList<Path>();
        final var folder = executable == null ? null : executable.toAbsolutePath().getParent();
        if (folder != null) {
            candidates.add(folder.resolve(FOLDER));
            final var parent = folder.getParent();
            if (parent != null) {
                candidates.add(parent.resolve(FOLDER));
                candidates.add(parent.resolve("lib").resolve(FOLDER));
            }
        }
        candidates.add(workingDirectory.resolve(FOLDER));
        return candidates.stream().filter(Files::isDirectory).findFirst();
    }
}
