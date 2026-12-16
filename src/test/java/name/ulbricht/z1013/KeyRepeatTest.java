package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;

final class KeyRepeatTest {

    private final KeyRepeat repeat = new KeyRepeat();

    @Test
    void aHeldKeyCountsOnce() {
        assertTrue(this.repeat.first(KeyCode.F5));
        assertFalse(this.repeat.first(KeyCode.F5));
        this.repeat.released();
        assertTrue(this.repeat.first(KeyCode.F5));
    }

    @Test
    void anotherKeyCounts() {
        assertTrue(this.repeat.first(KeyCode.F5));
        assertTrue(this.repeat.first(KeyCode.F9));
    }
}
