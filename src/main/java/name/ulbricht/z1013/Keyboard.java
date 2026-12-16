package name.ulbricht.z1013;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.function.IntUnaryOperator;

/// The original foil keyboard: 8 columns of 4 keys.
///
/// The CPU selects a column with `OUT (08H)` and reads its four rows on port B of the PIO,
/// bits 0–3, active low. Keys are numbered `row * 8 + column`:
///
/// | Row | Columns 0–7 |
/// |---|---|
/// | 0 | `@ A B C D E F G` |
/// | 1 | `H I J K L M N O` |
/// | 2 | `P Q R S T U V W` |
/// | 3 | `S1 S2 S3 S4 ← Space → Enter` |
///
/// With the monitor, S1 gives `X–_`, `0–7` and `8–?`; S2 gives `x y z { | } ~` and the
/// punctuation from space to `/`; S3 gives the lower case letters; S4 gives control codes
/// (S4 T clears the screen).
///
/// Besides keys held down directly, the keyboard types text: each character becomes a stroke
/// of one or two keys, held and then released long enough for the monitor's polling and
/// debouncing. A shift key goes down first, as a person types: the monitor scans the columns
/// one after the other and would otherwise see the key without its shift. The timing counts
/// clock cycles, so it does not depend on the speed of the emulation: at 2 MHz a stroke is held for
/// 40 ms and followed by 40 ms without a key, 12.5 characters a second; a shift key adds 20 ms.
///
/// A key goes up only after the program has read it: until the CPU has read the rows of its
/// column while it is down, a typed or struck key stays down after its time, and a held key
/// released on the PC stays down, for at most [#MAX_WAIT] clock cycles. Programs that look at
/// the keyboard only now and then, such as Mazogs every 256 ms, would otherwise miss a short
/// press; on the original one holds such a key until something happens.
///
/// The monitor finds the character of a key in a table in RAM, three base codes (rows 0–2) for
/// each shift key and for no shift key. Programs may rearrange it: the 3K BASIC swaps the
/// digits and the letters `H–W` for `INPUT`, so that digits need no shift key. Typed text
/// therefore looks up the keys of each character in that table when its stroke begins, and
/// uses the monitor's normal layout when the table does not hold the monitor's codes.
final class Keyboard {

    /// Number of keys.
    static final int KEYS = 32;

    /// Shift keys S1 to S4 and the other keys of row 3.
    static final int S1 = 24;
    static final int S2 = 25;
    static final int S3 = 26;
    static final int S4 = 27;
    static final int LEFT = 28;
    static final int SPACE = 29;
    static final int RIGHT = 30;
    static final int ENTER = 31;

    /// The character code of DEL, the last code the keyboard produces (S2 with `G`).
    static final char DELETE = 0x7F;

    /// The longest a key stays down waiting for the program to read it: 1 second at 2 MHz.
    static final long MAX_WAIT = 2_000_000;

    /// How long a key stays down after the program has first read it, at least: 10 ms at 2 MHz.
    /// The monitor reads each column twice and takes a key only if both agree, and repeats that,
    /// so a key must not go up right after the first read.
    static final long AFTER_READ = 20_000;

    // Phases of a typed stroke and their clock cycles: the shift key alone (longer than one scan of
    // all columns), then both keys, then nothing
    private static final int SHIFT = 0;
    private static final int HOLD = 1;
    private static final int RELEASE = 2;
    private static final long SHIFT_CYCLES = 40_000;
    private static final long HOLD_CYCLES = 80_000;
    private static final long RELEASE_CYCLES = 80_000;
    private static final String[] ROW_THREE = {"S1", "S2", "S3", "S4", "←", "SP", "→", "ENT"};
    private static final long NOT_READ = -1;
    private static final int ROWS = 4;
    private static final int COLUMNS = 8;
    private static final int CHARACTER_ROWS = 3;

    // The monitor's key table in RAM: the address of the base codes of rows 0–2 for no shift
    // key and S1 to S4, and the codes the monitor puts there at its start
    private static final int[] SHIFTS = {-1, S1, S2, S3, S4};
    private static final int[] TABLE = {0x44, 0x41, 0x3E, 0x3B, 0x35};
    private static final int[] MONITOR_CODES = {0x00, 0x08, 0x10, 0x20, 0x28, 0x30, 0x38, 0x40, 0x48, 0x50, 0x58,
        0x60, 0x68, 0x70, 0x78};

    // A typed character, or keys struck directly (character unused)
    private record Stroke(char character, int[] keys) { }

    private final IntUnaryOperator memory;
    private final boolean[] held = new boolean[KEYS];
    // The clock cycle the program first read a held key at since it went down (or NOT_READ), and held
    // keys released on the PC that wait, with the clock cycle of the release
    private final long[] readAt = new long[KEYS];
    private final boolean[] releasing = new boolean[KEYS];
    private final long[] releasedAt = new long[KEYS];
    private int waiting;
    private long now;
    private final Queue<Stroke> strokes = new ArrayDeque<>();
    private int[] stroke;
    private int phase;
    private long remaining;
    // Whether the program has read the key of the stroke, and how long it has been held
    private boolean strokeRead;
    private long strokeHeld;
    private long strokeAfterRead;
    private int column;

    /// Creates a keyboard that types with the key table in the computer's memory.
    ///
    /// @param memory reads a byte from an address
    Keyboard(final IntUnaryOperator memory) {
        this.memory = memory;
    }

    /// Holds a key down or releases it, as with the PC keyboard in positional mode. A released
    /// key stays down until [#AFTER_READ] clock cycles after the program first read it, for at most
    /// [#MAX_WAIT] clock cycles.
    ///
    /// @param key the key, `row * 8 + column`
    /// @param down `true` to press, `false` to release
    void set(final int key, final boolean down) {
        if (down) {
            // The PC repeats a key held down; only a new press has to be read
            if (!this.held[key] || this.releasing[key]) {
                this.readAt[key] = NOT_READ;
            }
            this.held[key] = true;
            if (this.releasing[key]) {
                this.releasing[key] = false;
                this.waiting--;
            }
        } else if (this.held[key] && !this.releasing[key]) {
            this.releasing[key] = true;
            this.releasedAt[key] = this.now;
            this.waiting++;
            letGo(key);
        }
    }

    // A released key goes up once the program had time to read it, or after waiting too long
    private void letGo(final int key) {
        if (this.readAt[key] != NOT_READ && this.now - this.readAt[key] >= AFTER_READ
                || this.now - this.releasedAt[key] >= MAX_WAIT) {
            this.held[key] = false;
            this.releasing[key] = false;
            this.waiting--;
        }
    }

    /// Releases the keys held down at once, as when the window loses the focus; typed text goes on.
    void release() {
        Arrays.fill(this.held, false);
        Arrays.fill(this.releasing, false);
        this.waiting = 0;
    }

    /// Releases all keys and forgets the text not yet typed.
    void clear() {
        release();
        this.strokes.clear();
        this.stroke = null;
    }

    /// Types a text. Characters the keyboard cannot produce are skipped.
    ///
    /// @param text the characters; `\r` presses Enter, `\b` and `\t` the left and the right arrow
    void type(final CharSequence text) {
        for (var index = 0; index < text.length(); index++) {
            final var character = text.charAt(index);
            if (keysFor(character).length > 0) {
                this.strokes.add(new Stroke(character, null));
            }
        }
    }

    /// Strikes one or two keys as one stroke, after the text and strokes still waiting, as a click
    /// on the on-screen keyboard does.
    ///
    /// @param keys a key, or a shift key and a key
    void strike(final int... keys) {
        this.strokes.add(new Stroke('\0', keys.clone()));
    }

    /// Returns whether typed text is still waiting or being typed.
    ///
    /// @return `true` while typing
    boolean typing() {
        return this.stroke != null || !this.strokes.isEmpty();
    }

    /// Advances the typing by the given clock cycles.
    ///
    /// @param cycles the clock cycles that passed
    void tick(final int cycles) {
        this.now += cycles;
        for (var key = 0; this.waiting > 0 && key < KEYS; key++) {
            if (this.releasing[key]) {
                letGo(key);
            }
        }
        if (this.stroke == null) {
            if (this.strokes.isEmpty()) {
                return;
            }
            final var next = this.strokes.remove();
            this.stroke = next.keys() != null ? next.keys() : keysFor(next.character(), this.memory);
            this.phase = this.stroke.length > 1 ? SHIFT : HOLD;
            this.remaining = this.phase == SHIFT ? SHIFT_CYCLES : HOLD_CYCLES;
            this.strokeRead = false;
            this.strokeHeld = 0;
            this.strokeAfterRead = 0;
        }
        this.remaining -= cycles;
        if (this.phase == HOLD) {
            this.strokeHeld += cycles;
            if (this.strokeRead) {
                this.strokeAfterRead += cycles;
            }
        }
        if (this.remaining <= 0) {
            if (this.phase == SHIFT) {
                this.phase = HOLD;
                this.remaining = HOLD_CYCLES;
            } else if (this.phase == HOLD) {
                // Up only a while after the program has read the key, or after waiting too long
                if (this.strokeRead && this.strokeAfterRead >= AFTER_READ || this.strokeHeld >= MAX_WAIT) {
                    this.phase = RELEASE;
                    this.remaining = RELEASE_CYCLES;
                }
            } else {
                this.stroke = null;
            }
        }
    }

    /// Latches the column the CPU selects with `OUT (08H)`.
    ///
    /// @param value the byte written; bits 0–2 select the column
    void selectColumn(final int value) {
        this.column = value & (COLUMNS - 1);
    }

    /// Returns the column the CPU selected last.
    ///
    /// @return 0 to 7
    int column() {
        return this.column;
    }

    /// Returns the keys that are down now, held or typed.
    ///
    /// @return the key numbers in ascending order
    List<Integer> pressedKeys() {
        final var keys = new ArrayList<Integer>();
        for (var key = 0; key < KEYS; key++) {
            if (pressed(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    /// Returns the label of a key.
    ///
    /// @param key the key, `row * 8 + column`
    /// @return the letter, or `S1`–`S4`, `←`, `SP`, `→`, `ENT` for row 3
    static String keyName(final int key) {
        return key < S1 ? String.valueOf((char) ('@' + key)) : ROW_THREE[key - S1];
    }

    /// Returns the rows of the selected column, as they stand at port B of the PIO.
    ///
    /// @return bits 0–3, 0 for a pressed key
    int rows() {
        var rows = 0x0F;
        for (var row = 0; row < ROWS; row++) {
            final var key = row * COLUMNS + this.column;
            if (pressed(key)) {
                rows &= ~(1 << row);
            }
        }
        return rows;
    }

    /// Takes note that the program has read the rows of the selected column: the keys down in it may go
    /// up.
    void markRead() {
        for (var row = 0; row < ROWS; row++) {
            final var key = row * COLUMNS + this.column;
            if (this.held[key] && this.readAt[key] == NOT_READ) {
                this.readAt[key] = this.now;
            }
            if (this.phase == HOLD && this.stroke != null && this.stroke[this.stroke.length - 1] == key) {
                this.strokeRead = true;
            }
        }
    }

    private boolean pressed(final int key) {
        if (this.held[key]) {
            return true;
        }
        if (this.stroke == null || this.phase == RELEASE) {
            return false;
        }
        if (this.phase == SHIFT) {
            return this.stroke[0] == key;
        }
        for (final var typed : this.stroke) {
            if (typed == key) {
                return true;
            }
        }
        return false;
    }

    /// Swaps the case of an ASCII letter. The Z1013 gives upper case letters without a shift
    /// key, so typing on a PC keyboard without Shift should give them too.
    ///
    /// @param character the character typed on the PC
    /// @return the letter in the other case, or the character unchanged
    static char swapCase(final char character) {
        if (character >= 'A' && character <= 'Z') {
            return (char) (character + ('a' - 'A'));
        }
        if (character >= 'a' && character <= 'z') {
            return (char) (character - ('a' - 'A'));
        }
        return character;
    }

    /// Returns the keys that produce a character with the key table in memory, or with the
    /// monitor's normal layout if the table does not hold the monitor's codes.
    ///
    /// @param character the character
    /// @param memory reads a byte from an address
    /// @return one key, or a shift key and a key; empty if the keyboard cannot produce it
    static int[] keysFor(final char character, final IntUnaryOperator memory) {
        final var normal = keysFor(character);
        if (normal.length == 0 || normal[normal.length - 1] >= S1) {
            return normal;
        }
        final var codes = new int[TABLE.length * CHARACTER_ROWS];
        for (var index = 0; index < codes.length; index++) {
            codes[index] = memory.applyAsInt(TABLE[index / CHARACTER_ROWS] + index % CHARACTER_ROWS) & 0xFF;
        }
        final var sorted = codes.clone();
        Arrays.sort(sorted);
        if (!Arrays.equals(sorted, MONITOR_CODES)) {
            return normal;
        }
        for (var index = 0; index < codes.length; index++) {
            if (character >= codes[index] && character < codes[index] + COLUMNS) {
                final var key = index % CHARACTER_ROWS * COLUMNS + character - codes[index];
                final var shift = SHIFTS[index / CHARACTER_ROWS];
                return shift < 0 ? new int[] {key} : new int[] {shift, key};
            }
        }
        return normal;
    }

    /// Returns the keys that produce a character with the monitor in its normal (alpha) mode.
    ///
    /// @param character the character
    /// @return one key, or a shift key and a key; empty if the keyboard cannot produce it
    static int[] keysFor(final char character) {
        if (character == ' ') {
            return new int[] {SPACE};
        }
        if (character == '\r') {
            return new int[] {ENTER};
        }
        if (character == '\b') {
            return new int[] {LEFT};
        }
        if (character == '\t') {
            return new int[] {RIGHT};
        }
        final int shift;
        final int key;
        if (character >= '@' && character <= 'W') {
            return new int[] {character - '@'};
        } else if (character >= 'X' && character <= '_') {
            shift = S1;
            key = character - 'X';
        } else if (character >= '0' && character <= '?') {
            shift = S1;
            key = COLUMNS + character - '0';
        } else if (character >= 'x' && character <= DELETE) {
            shift = S2;
            key = character - 'x';
        } else if (character >= '!' && character <= '/') {
            shift = S2;
            key = COLUMNS + character - ' ';
        } else if (character >= '`' && character <= 'w') {
            shift = S3;
            key = character - '`';
        } else if (character < 0x18) {
            // control codes: 10–17 in row 0, 00–07 in row 1, 08–0F in row 2
            shift = S4;
            key = (character + COLUMNS) % (COLUMNS * 3);
        } else {
            return new int[0];
        }
        return new int[] {shift, key};
    }
}
