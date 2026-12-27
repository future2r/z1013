package name.ulbricht.z1013.machine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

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
public final class Keyboard {

    /// Number of keys.
    public static final int KEYS = 32;

    /// The shift key S1.
    public static final int S1 = 24;

    /// The shift key S2.
    public static final int S2 = 25;

    /// The shift key S3.
    public static final int S3 = 26;

    /// The shift key S4.
    public static final int S4 = 27;

    /// The left arrow.
    public static final int LEFT = 28;

    /// The space bar.
    public static final int SPACE = 29;

    /// The right arrow.
    public static final int RIGHT = 30;

    /// Enter.
    public static final int ENTER = 31;

    /// The character code of DEL, the last code the keyboard produces (S2 with `G`).
    public static final char DELETE = 0x7F;

    /// The longest a key stays down waiting for the program to read it: 1 second at 2 MHz.
    static final long MAX_WAIT = 2_000_000;

    /// How long a key stays down after the program has first read it, at least: 10 ms at 2 MHz.
    /// The monitor reads each column twice and takes a key only if both agree, and repeats that,
    /// so a key must not go up right after the first read.
    static final long AFTER_READ = 20_000;

    private static final String[] ROW_THREE = {"S1", "S2", "S3", "S4", "←", "SP", "→", "ENT"};
    private static final long NOT_READ = -1;
    private static final int ROWS = 4;
    private static final int COLUMNS = 8;

    private final IntUnaryOperator memory;
    private final boolean[] held = new boolean[KEYS];
    // The clock cycle the program first read a held key at since it went down (or NOT_READ), and held
    // keys released on the PC that wait, with the clock cycle of the release
    private final long[] readAt = new long[KEYS];
    private final boolean[] releasing = new boolean[KEYS];
    private final long[] releasedAt = new long[KEYS];
    private int waiting;
    private long now;
    // The keys of the strokes still to come; those of a character are looked up when its stroke begins
    private final Queue<Supplier<int[]>> waitingStrokes = new ArrayDeque<>();
    // The stroke being typed, or null
    private Stroke stroke;
    private int column;

    /// Creates a keyboard that types with the key table in the computer's memory.
    ///
    /// @param memory reads a byte from an address
    public Keyboard(final IntUnaryOperator memory) {
        this.memory = memory;
    }

    /// Holds a key down, as with the PC keyboard in positional mode.
    ///
    /// @param key the key, `row * 8 + column`
    public void press(final int key) {
        // The PC repeats a key held down; only a new press has to be read
        if (this.held[key] && !this.releasing[key]) {
            return;
        }
        this.held[key] = true;
        this.readAt[key] = NOT_READ;
        if (this.releasing[key]) {
            this.releasing[key] = false;
            this.waiting--;
        }
    }

    /// Releases a key held down. It stays down until [#AFTER_READ] clock cycles after the program
    /// first read it, for at most [#MAX_WAIT] clock cycles.
    ///
    /// @param key the key, `row * 8 + column`
    public void release(final int key) {
        if (this.held[key] && !this.releasing[key]) {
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
    public void releaseAll() {
        Arrays.fill(this.held, false);
        Arrays.fill(this.releasing, false);
        this.waiting = 0;
    }

    /// Releases all keys and forgets the text not yet typed.
    public void clear() {
        releaseAll();
        this.waitingStrokes.clear();
        this.stroke = null;
    }

    /// Types a text. Characters the keyboard cannot produce are skipped.
    ///
    /// @param text the characters; `\r` presses Enter, `\b` and `\t` the left and the right arrow
    public void type(final CharSequence text) {
        for (var index = 0; index < text.length(); index++) {
            final var character = text.charAt(index);
            if (KeyboardLayout.keysFor(character).length > 0) {
                this.waitingStrokes.add(() -> KeyboardLayout.keysFor(character, this.memory));
            }
        }
    }

    /// Strikes one or two keys as one stroke, after the text and strokes still waiting, as a click
    /// on the on-screen keyboard does.
    ///
    /// @param keys a key, or a shift key and a key
    public void strike(final int... keys) {
        final var struck = keys.clone();
        this.waitingStrokes.add(() -> struck);
    }

    /// Returns whether typed text is still waiting or being typed.
    ///
    /// @return `true` while typing
    public boolean typing() {
        return this.stroke != null || !this.waitingStrokes.isEmpty();
    }

    /// Advances the typing by the given clock cycles.
    ///
    /// @param cycles the clock cycles that passed
    public void tick(final int cycles) {
        this.now += cycles;
        for (var key = 0; this.waiting > 0 && key < KEYS; key++) {
            if (this.releasing[key]) {
                letGo(key);
            }
        }
        if (this.stroke == null && !this.waitingStrokes.isEmpty()) {
            this.stroke = new Stroke(this.waitingStrokes.remove().get());
        }
        if (this.stroke != null && !this.stroke.tick(cycles)) {
            this.stroke = null;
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
    public int column() {
        return this.column;
    }

    /// Returns the keys that are down now, held or typed.
    ///
    /// @return the key numbers in ascending order
    public List<Integer> pressedKeys() {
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
    public static String keyName(final int key) {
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
            if (this.stroke != null) {
                this.stroke.markRead(key);
            }
        }
    }

    private boolean pressed(final int key) {
        return this.held[key] || this.stroke != null && this.stroke.presses(key);
    }
}
