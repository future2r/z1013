package name.ulbricht.z1013;

import javafx.scene.input.KeyEvent;

import name.ulbricht.z1013.machine.Keyboard;
import name.ulbricht.z1013.machine.KeyboardLayout;

/// What the keys of the PC keyboard type on the Z1013 when characters are translated.
///
/// Windows reports AltGr as Ctrl and Alt together. Characters typed with it, such as `@`, `[` and `]`
/// on a German keyboard, are ordinary characters and no control codes.
final class KeyInput {

    private KeyInput() {
    }

    /// Returns whether the control key is down, and not as a part of AltGr.
    ///
    /// @param event the key event
    /// @return `true` for Ctrl
    static boolean control(final KeyEvent event) {
        return event.isControlDown() && !event.isAltDown();
    }

    /// Returns the text a key types when it goes down: Enter, the arrows and control codes.
    ///
    /// @param event the key pressed event
    /// @return the text, empty for the space bar, whose character follows in the key typed event (it must
    ///     not operate the control with the focus as well), or `null` for a key that belongs to
    ///     the user interface or types a character
    static String pressed(final KeyEvent event) {
        final var code = event.getCode();
        if (control(event) && code.isLetterKey()) {
            return String.valueOf((char) (code.getChar().charAt(0) - '@'));
        }
        return switch (code) {
            case ENTER -> "\r";
            case BACK_SPACE, LEFT -> "\b";
            case RIGHT -> "\t";
            case SPACE -> "";
            default -> null;
        };
    }

    /// Returns the text a printable character types. The monitor works in upper case, so the case is
    /// swapped.
    ///
    /// @param event the key typed event
    /// @return the character, or `null` if it is none the Z1013 knows
    static String typed(final KeyEvent event) {
        final var text = event.getCharacter();
        if (text.length() != 1 || control(event)) {
            return null;
        }
        final var character = KeyboardLayout.swapCase(text.charAt(0));
        return character >= ' ' && character < Keyboard.DELETE ? String.valueOf(character) : null;
    }
}
