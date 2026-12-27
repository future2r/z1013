package name.ulbricht.z1013.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

/// Finds the keys that produce a character: with the monitor's normal layout or with the key table
/// in RAM, which programs may rearrange.
public final class KeyboardLayout {

    private static final int COLUMNS = 8;
    private static final int CHARACTER_ROWS = 3;
    private static final int NO_SHIFT = -1;

    // The characters of neighbouring keys, in the monitor's normal (alpha) mode
    private static final List<Range> NORMAL = List.of(
            new Range('@', 'W', NO_SHIFT, 0),
            new Range('X', '_', Keyboard.S1, 0),
            new Range('0', '?', Keyboard.S1, 8),
            new Range('x', Keyboard.DELETE, Keyboard.S2, 0),
            new Range('!', '/', Keyboard.S2, 9),
            new Range('`', 'w', Keyboard.S3, 0),
            // Control codes
            new Range(0x10, 0x17, Keyboard.S4, 0),
            new Range(0x00, 0x0F, Keyboard.S4, 8));

    // The monitor's key table in RAM: the address of the base codes of rows 0–2 for no shift
    // key and S1 to S4, and the codes the monitor puts there at its start
    private static final int[] SHIFTS = {NO_SHIFT, Keyboard.S1, Keyboard.S2, Keyboard.S3, Keyboard.S4};
    private static final int[] TABLE = {0x44, 0x41, 0x3E, 0x3B, 0x35};
    private static final int[] MONITOR_CODES = {0x00, 0x08, 0x10, 0x20, 0x28, 0x30, 0x38, 0x40, 0x48, 0x50, 0x58,
        0x60, 0x68, 0x70, 0x78};

    /// Consecutive characters on consecutive keys, all with the same shift key.
    private record Range(int first, int last, int shift, int firstKey) {

        boolean contains(final char character) {
            return character >= this.first && character <= this.last;
        }

        int[] keys(final char character) {
            final var key = this.firstKey + character - this.first;
            return this.shift == NO_SHIFT ? new int[] {key} : new int[] {this.shift, key};
        }
    }

    private KeyboardLayout() {
    }

    /// Swaps the case of an ASCII letter. The Z1013 gives upper case letters without a shift
    /// key, so typing on a PC keyboard without Shift should give them too.
    ///
    /// @param character the character typed on the PC
    /// @return the letter in the other case, or the character unchanged
    public static char swapCase(final char character) {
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
        if (normal.length == 0 || normal[normal.length - 1] >= Keyboard.S1) {
            return normal;
        }
        final var table = readTable(memory);
        return holdsMonitorCodes(table) ? keysIn(table, character, normal) : normal;
    }

    /// Returns the keys that produce a character with the monitor in its normal (alpha) mode.
    ///
    /// @param character the character
    /// @return one key, or a shift key and a key; empty if the keyboard cannot produce it
    static int[] keysFor(final char character) {
        return switch (character) {
            case ' ' -> new int[] {Keyboard.SPACE};
            case '\r' -> new int[] {Keyboard.ENTER};
            case '\b' -> new int[] {Keyboard.LEFT};
            case '\t' -> new int[] {Keyboard.RIGHT};
            default -> keysIn(NORMAL, character, new int[0]);
        };
    }

    private static int[] keysIn(final List<Range> ranges, final char character, final int[] otherwise) {
        for (final var range : ranges) {
            if (range.contains(character)) {
                return range.keys(character);
            }
        }
        return otherwise;
    }

    // Each entry of the table is the code of the first key of a row
    private static List<Range> readTable(final IntUnaryOperator memory) {
        final var ranges = new ArrayList<Range>();
        for (var layer = 0; layer < TABLE.length; layer++) {
            for (var row = 0; row < CHARACTER_ROWS; row++) {
                final var code = memory.applyAsInt(TABLE[layer] + row) & 0xFF;
                ranges.add(new Range(code, code + COLUMNS - 1, SHIFTS[layer], row * COLUMNS));
            }
        }
        return ranges;
    }

    private static boolean holdsMonitorCodes(final List<Range> table) {
        return Arrays.equals(table.stream().mapToInt(Range::first).sorted().toArray(), MONITOR_CODES);
    }
}
