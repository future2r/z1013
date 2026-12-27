package name.ulbricht.z1013.machine;

import java.util.Arrays;

/// Keys typed as one stroke: a shift key goes down first, then the key with it, then both go up. The
/// key stays down until the program has read it.
final class Stroke {

    private enum Phase {

        /// The shift key alone, longer than one scan of all columns.
        SHIFT(40_000),
        /// All keys of the stroke.
        HOLD(80_000),
        /// No key.
        RELEASE(80_000);

        // The least clock cycles it takes
        private final long cycles;

        Phase(final long cycles) {
            this.cycles = cycles;
        }
    }

    private final int[] keys;
    private Phase phase;
    // Clock cycles left in the phase
    private long remaining;
    private boolean read;
    // Clock cycles all keys have been down, and those of them after the program has read the key
    private long held;
    private long heldAfterRead;

    /// Begins a stroke.
    ///
    /// @param keys a key, or a shift key and a key
    Stroke(final int[] keys) {
        this.keys = keys;
        begin(keys.length > 1 ? Phase.SHIFT : Phase.HOLD);
    }

    /// Advances the stroke.
    ///
    /// @param cycles the clock cycles that passed
    /// @return `false` when the stroke is over
    boolean tick(final int cycles) {
        this.remaining -= cycles;
        if (this.phase == Phase.HOLD) {
            this.held += cycles;
            if (this.read) {
                this.heldAfterRead += cycles;
            }
        }
        if (this.remaining > 0) {
            return true;
        }
        switch (this.phase) {
            case SHIFT -> begin(Phase.HOLD);
            case HOLD -> {
                // Up only a while after the program has read the key, or after waiting too long
                if (this.read && this.heldAfterRead >= Keyboard.AFTER_READ || this.held >= Keyboard.MAX_WAIT) {
                    begin(Phase.RELEASE);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /// Returns whether the stroke holds a key down now.
    ///
    /// @param key the key, `row * 8 + column`
    /// @return `true` if the key is down
    boolean presses(final int key) {
        return switch (this.phase) {
            case SHIFT -> this.keys[0] == key;
            case HOLD -> Arrays.stream(this.keys).anyMatch(typed -> typed == key);
            case RELEASE -> false;
        };
    }

    /// Takes note that the program has read a key. Only the key itself counts, not its shift key.
    ///
    /// @param key the key, `row * 8 + column`
    void markRead(final int key) {
        if (this.phase == Phase.HOLD && this.keys[this.keys.length - 1] == key) {
            this.read = true;
        }
    }

    private void begin(final Phase next) {
        this.phase = next;
        this.remaining = next.cycles;
    }
}
