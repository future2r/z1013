package name.ulbricht.z1013.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.ResourceBundle;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.JavaFx;
import name.ulbricht.z1013.machine.Keyboard;

final class KeyboardViewTest {

    @BeforeAll
    static void startPlatform() {
        JavaFx.startHeadless();
    }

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

    @Test
    void clicksStrikeKeysInTheLayerSelected() throws Exception {
        JavaFx.run(() -> {
            final var keyboard = new Keyboard(_ -> 0);
            final var view = new KeyboardView(keyboard, ResourceBundle.getBundle("name.ulbricht.z1013.messages"));
            view.click(Keyboard.S1);
            assertEquals(List.of(1, Keyboard.S1), struck(view, keyboard, 1));
            // The fourth row has no layers
            assertEquals(List.of(Keyboard.ENTER), struck(view, keyboard, Keyboard.ENTER));
            view.click(Keyboard.S1);
            assertEquals(List.of(1), struck(view, keyboard, 1));
        });
    }

    // Clicks a key and returns the keys of its stroke
    private static List<Integer> struck(final KeyboardView view, final Keyboard keyboard, final int key) {
        view.click(key);
        List<Integer> keys = List.of();
        while (keyboard.typing()) {
            keyboard.tick(10_000);
            if (keyboard.pressedKeys().size() > keys.size()) {
                keys = keyboard.pressedKeys();
            }
        }
        return keys;
    }
}
