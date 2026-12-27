package name.ulbricht.z1013.files;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class FoldersTest {

    private final Preferences node = Preferences.userRoot().node("name/ulbricht/z1013/test-files");

    @TempDir
    private Path temp;

    @AfterEach
    void removeNode() throws BackingStoreException {
        this.node.removeNode();
    }

    @Test
    void firstTheExamples() throws IOException {
        final var examples = Files.createDirectories(this.temp.resolve("examples"));
        assertEquals(Optional.of(examples), new Folders(this.node, Optional.of(examples)).initial());
    }

    @Test
    void thenTheFolderOfTheLastFileAlsoAfterARestart() throws IOException {
        final var examples = Files.createDirectories(this.temp.resolve("examples"));
        final var own = Files.createDirectories(this.temp.resolve("own"));
        new Folders(this.node, Optional.of(examples)).used(own.resolve("game.z80"));
        assertEquals(Optional.of(own), new Folders(this.node, Optional.of(examples)).initial());
    }

    @Test
    void aFolderThatIsGoneFallsBackToTheExamples() throws IOException {
        final var examples = Files.createDirectories(this.temp.resolve("examples"));
        final var folders = new Folders(this.node, Optional.of(examples));
        folders.used(this.temp.resolve("deleted").resolve("game.z80"));
        assertEquals(Optional.of(examples), folders.initial());
    }

    @Test
    void withoutExamplesAndUseThereIsNoFolder() {
        assertEquals(Optional.empty(), new Folders(this.node, Optional.empty()).initial());
    }
}
