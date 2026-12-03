package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;

final class KeyboardViewTest {

    @Test
    void lettersKeepTheirPlaces() {
        assertEquals(1, KeyboardView.keyAt(KeyCode.A));
        assertEquals(8, KeyboardView.keyAt(KeyCode.H));
        assertEquals(23, KeyboardView.keyAt(KeyCode.W));
        assertEquals(0, KeyboardView.keyAt(KeyCode.AT));
    }

    @Test
    void functionKeysAreTheShiftKeys() {
        assertEquals(Keyboard.S1, KeyboardView.keyAt(KeyCode.F1));
        assertEquals(Keyboard.S4, KeyboardView.keyAt(KeyCode.F4));
        assertEquals(Keyboard.LEFT, KeyboardView.keyAt(KeyCode.BACK_SPACE));
        assertEquals(Keyboard.ENTER, KeyboardView.keyAt(KeyCode.ENTER));
    }

    @Test
    void keysWithoutAPlaceGiveNothing() {
        assertEquals(-1, KeyboardView.keyAt(KeyCode.X));
        assertEquals(-1, KeyboardView.keyAt(KeyCode.DIGIT1));
        assertEquals(-1, KeyboardView.keyAt(KeyCode.F5));
    }
}
