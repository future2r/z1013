package name.ulbricht.z1013.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class ExamplesDirectoryTest {

    @Test
    void theFolderIsFoundNextToTheExecutableOnWindows(@TempDir final Path app) throws IOException {
        final var folder = Files.createDirectories(app.resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(app.resolve("Z1013.exe"), app.resolve("elsewhere")));
    }

    @Test
    void theFolderIsFoundInLibOnLinux(@TempDir final Path app) throws IOException {
        final var folder = Files.createDirectories(app.resolve("lib").resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(app.resolve("bin").resolve("Z1013"), app));
    }

    @Test
    void theFolderIsFoundInContentsOnMacos(@TempDir final Path app) throws IOException {
        final var contents = app.resolve("Contents");
        final var folder = Files.createDirectories(contents.resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(contents.resolve("MacOS").resolve("Z1013"), app));
    }

    @Test
    void fromTheProjectItIsTheProjectsFolder() {
        final var project = Path.of("").toAbsolutePath();
        assertEquals(Optional.of(project.resolve(Examples.FOLDER)), Examples.directory(null, project));
    }

    @Test
    void withoutTheFolderThereIsNone(@TempDir final Path app) {
        assertFalse(Examples.directory(app.resolve("Z1013.exe"), app).isPresent());
    }
}
