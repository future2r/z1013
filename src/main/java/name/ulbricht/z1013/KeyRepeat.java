package name.ulbricht.z1013;

import javafx.scene.input.KeyCode;

/// Tells the first press of a key from the presses the PC repeats while the key is held down, for keys
/// that switch something on and off.
final class KeyRepeat {

    private KeyCode down;

    /// Takes a press of a key.
    ///
    /// @param code the key
    /// @return `true` for the first press, `false` for a repeated one
    boolean first(final KeyCode code) {
        final var first = code != this.down;
        this.down = code;
        return first;
    }

    /// Takes the release of any key, or the loss of the focus, after which no release arrives.
    void released() {
        this.down = null;
    }
}
