package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Keyboard;
import name.ulbricht.z1013.machine.Phosphor;
import name.ulbricht.z1013.settings.KeyboardMode;
import name.ulbricht.z1013.settings.Scaling;

final class MessagesTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("%[-+#0-9.$]*[a-zA-Z%]");

    @Test
    void germanAndEnglishHaveTheSameKeys() throws IOException {
        assertEquals(load("messages.properties").stringPropertyNames(),
                load("messages_de.properties").stringPropertyNames());
    }

    @Test
    void bothLanguagesUseTheSamePlaceholders() throws IOException {
        final var english = load("messages.properties");
        final var german = load("messages_de.properties");
        for (final var key : english.stringPropertyNames()) {
            assertEquals(placeholders(english.getProperty(key)), placeholders(german.getProperty(key)), key);
        }
    }

    @Test
    void everyChoiceHasItsText() throws IOException {
        final var keys = load("messages.properties").stringPropertyNames();
        assertTexts(keys, "clock.", ClockRate.values());
        assertTexts(keys, "settings.keyboard.", KeyboardMode.values());
        assertTexts(keys, "status.keyboard.", KeyboardMode.values());
        assertTexts(keys, "settings.phosphor.", Phosphor.values());
        assertTexts(keys, "settings.scaling.", Scaling.values());
        for (var key = Keyboard.S1; key <= Keyboard.S4; key++) {
            assertTrue(keys.contains("keyboard.layer." + Keyboard.keyName(key)), Keyboard.keyName(key));
        }
    }

    private static void assertTexts(final Set<String> keys, final String prefix, final Enum<?>[] values) {
        for (final var value : values) {
            assertTrue(keys.contains(prefix + value.name()), prefix + value.name());
        }
    }

    // The format specifiers in their order, which is the order of the arguments
    private static List<String> placeholders(final String text) {
        return PLACEHOLDER.matcher(text).results().map(MatchResult::group).toList();
    }

    private static Properties load(final String name) throws IOException {
        final var stream = MessagesTest.class.getResourceAsStream(name);
        assertNotNull(stream, name);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            final var properties = new Properties();
            properties.load(reader);
            return properties;
        }
    }
}
