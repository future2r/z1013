package name.ulbricht.z1013.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

import org.junit.jupiter.api.Test;

final class AboutTest {

    private final ResourceBundle english = load("/name/ulbricht/z1013/messages.properties");
    private final ResourceBundle german = load("/name/ulbricht/z1013/messages_de.properties");

    @Test
    void versionComesFromTheModule() {
        final var about = About.of(Optional.of("1.0.2"), Runtime.Version.parse("27.0.1+8"), "27.0.1.1",
                "Windows 11", "10.0", "amd64", this.english);
        assertEquals(new About("Version 1.0.2", "27.0.1+8", "27.0.1.1", "Windows 11 10.0 (amd64)"), about);
    }

    @Test
    void withoutAModuleVersionItIsADevelopmentVersion() {
        final var java = Runtime.Version.parse("27");
        assertEquals("Development version",
                About.of(Optional.empty(), java, "27", "Linux", "6.8", "aarch64", this.english).version());
        assertEquals("Entwicklungsversion",
                About.of(Optional.of(" "), java, "27", "Linux", "6.8", "aarch64", this.german).version());
    }

    @Test
    void unknownJavaFxVersionIsNamed() {
        assertEquals("unbekannt", About.of(Optional.of("1.0.0"), Runtime.version(), null, "Mac OS X", "15.1",
                "aarch64", this.german).javafx());
    }

    @Test
    void currentFactsAreFilledIn() {
        final var about = About.current(this.english);
        assertEquals(Runtime.version().toString(), about.java());
        assertFalse(about.version().isBlank());
        assertEquals("%s %s (%s)".formatted(System.getProperty("os.name"), System.getProperty("os.version"),
                System.getProperty("os.arch")), about.system());
    }

    // One language exactly, without falling back to the default locale
    private static ResourceBundle load(final String name) {
        try (var reader = new InputStreamReader(AboutTest.class.getResourceAsStream(name), StandardCharsets.UTF_8)) {
            return new PropertyResourceBundle(reader);
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
