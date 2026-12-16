package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.event.EventType;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import org.junit.jupiter.api.Test;

final class KeyInputTest {

    @Test
    void charactersAreTypedWithTheCaseSwapped() {
        assertEquals("A", KeyInput.typed(typed("a", false, false)));
        assertEquals("a", KeyInput.typed(typed("A", false, false)));
        assertEquals("7", KeyInput.typed(typed("7", false, false)));
        assertEquals(" ", KeyInput.typed(typed(" ", false, false)));
        assertNull(KeyInput.typed(typed("ä", false, false)));
        assertNull(KeyInput.typed(typed("\r", false, false)));
        assertNull(KeyInput.typed(typed("", false, false)));
        assertNull(KeyInput.typed(typed("a", true, false)));
    }

    @Test
    void altGrTypesCharactersInsteadOfControlCodes() {
        // Windows reports AltGr+Q on a German keyboard as Ctrl+Alt+Q, then @
        final var pressed = pressed(KeyCode.Q, true, true);
        assertFalse(KeyInput.control(pressed));
        assertNull(KeyInput.pressed(pressed));
        assertEquals("@", KeyInput.typed(typed("@", true, true)));
        assertEquals("[", KeyInput.typed(typed("[", true, true)));
    }

    @Test
    void controlAndALetterTypeAControlCode() {
        final var pressed = pressed(KeyCode.A, true, false);
        assertTrue(KeyInput.control(pressed));
        assertEquals("\u0001", KeyInput.pressed(pressed));
        assertEquals("\n", KeyInput.pressed(pressed(KeyCode.J, true, false)));
        assertNull(KeyInput.pressed(pressed(KeyCode.A, false, false)));
    }

    @Test
    void keysWithoutACharacter() {
        assertEquals("\r", KeyInput.pressed(pressed(KeyCode.ENTER, false, false)));
        assertEquals("\b", KeyInput.pressed(pressed(KeyCode.BACK_SPACE, false, false)));
        assertEquals("\b", KeyInput.pressed(pressed(KeyCode.LEFT, false, false)));
        assertEquals("\t", KeyInput.pressed(pressed(KeyCode.RIGHT, false, false)));
        assertNull(KeyInput.pressed(pressed(KeyCode.TAB, false, false)));
        // Taken, so that it does not press the button with the focus; the character follows
        assertEquals("", KeyInput.pressed(pressed(KeyCode.SPACE, false, false)));
    }

    private static KeyEvent pressed(final KeyCode code, final boolean control, final boolean alt) {
        return event(KeyEvent.KEY_PRESSED, KeyEvent.CHAR_UNDEFINED, code, control, alt);
    }

    private static KeyEvent typed(final String character, final boolean control, final boolean alt) {
        return event(KeyEvent.KEY_TYPED, character, KeyCode.UNDEFINED, control, alt);
    }

    private static KeyEvent event(final EventType<KeyEvent> type, final String character, final KeyCode code,
            final boolean control, final boolean alt) {
        return new KeyEvent(type, character, "", code, false, control, alt, false);
    }
}
