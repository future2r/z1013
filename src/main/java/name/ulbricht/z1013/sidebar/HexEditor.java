package name.ulbricht.z1013.sidebar;

import java.util.HashSet;
import java.util.Set;

import name.ulbricht.z1013.machine.Z1013;

/// The state of the Memory tab: which part of memory is shown, the selected byte and the hex
/// digit typed so far. Two digits make a byte, which is written at once, also while the computer
/// runs, and the selection moves on to the next byte. Only RAM and video RAM take bytes.
public final class HexEditor {

    /// The bytes per row.
    static final int COLUMNS = 8;

    /// The rows shown.
    static final int ROWS = 16;

    private static final int SHOWN = COLUMNS * ROWS;
    private static final int ADDRESS_MASK = 0xFFFF;
    private static final int ROW_MASK = 0xFFF8;
    private static final int HEX = 16;
    // When following the PC, it gets this many rows above it
    private static final int ROWS_BEFORE_PC = 2;

    private final Z1013 computer;
    private final Set<Integer> changed = new HashSet<>();
    private int base;
    private int selected;
    private int pending = -1;
    private boolean following = true;

    /// Creates the editor, showing memory from 0000 and following the PC.
    ///
    /// @param computer the computer whose memory it edits
    HexEditor(final Z1013 computer) {
        this.computer = computer;
    }

    /// Returns the first address shown.
    ///
    /// @return the address of the top left byte, a multiple of [#COLUMNS]
    int base() {
        return this.base;
    }

    /// Returns the address of a byte shown.
    ///
    /// @param row the row, 0 to [#ROWS] - 1
    /// @param column the column, 0 to [#COLUMNS] - 1
    /// @return the address
    int address(final int row, final int column) {
        return this.base + row * COLUMNS + column & ADDRESS_MASK;
    }

    /// Returns the selected address.
    ///
    /// @return the address
    int selected() {
        return this.selected;
    }

    /// Returns the hex digit typed for the selected byte so far.
    ///
    /// @return 0 to 15, or -1 when no digit is waiting
    int pending() {
        return this.pending;
    }

    /// Returns whether a byte was written here.
    ///
    /// @param address the address
    /// @return `true` if it was written since the last [#clearChanges]
    boolean changed(final int address) {
        return this.changed.contains(address);
    }

    /// Forgets which bytes were written, as after a reset.
    void clearChanges() {
        this.changed.clear();
    }

    /// Returns whether the rows shown follow the PC. Every choice of other rows or of a byte ends it.
    ///
    /// @return `true` while following
    boolean following() {
        return this.following;
    }

    /// Starts or ends following the PC.
    ///
    /// @param on `true` to follow it
    void setFollowing(final boolean on) {
        this.following = on;
    }

    /// Shows memory from an address on and selects it.
    ///
    /// @param address the address
    void show(final int address) {
        this.following = false;
        this.base = address & ROW_MASK;
        this.selected = address & ADDRESS_MASK;
        this.pending = -1;
    }

    /// Selects a byte and shows it.
    ///
    /// @param address the address
    void select(final int address) {
        this.following = false;
        this.selected = address & ADDRESS_MASK;
        this.pending = -1;
        reveal(this.selected);
    }

    /// Moves the selection.
    ///
    /// @param delta the bytes to move, negative backwards; it wraps around the address space
    void move(final int delta) {
        select(this.selected + delta);
    }

    /// Scrolls the rows shown; the selection stays where it is.
    ///
    /// @param rows the rows to scroll, negative upwards
    void scroll(final int rows) {
        this.following = false;
        this.base = this.base + rows * COLUMNS & ROW_MASK;
    }

    /// Takes the PC into view if it is outside, with a few rows above it, while following it.
    ///
    /// @param pc the program counter
    void follow(final int pc) {
        if (this.following && !visible(pc)) {
            this.base = (pc & ROW_MASK) - ROWS_BEFORE_PC * COLUMNS & ROW_MASK;
        }
    }

    /// Returns whether an address is shown.
    ///
    /// @param address the address
    /// @return `true` if it is in one of the rows shown
    boolean visible(final int address) {
        return (address - this.base & ADDRESS_MASK) < SHOWN;
    }

    /// Takes a hex digit for the selected byte, which comes into view; the second one writes it and
    /// selects the next byte.
    ///
    /// @param character the character typed
    /// @return `false` if it is no hex digit or the selected byte cannot be written
    public boolean type(final char character) {
        final var digit = Character.digit(character, HEX);
        if (digit < 0 || !this.computer.writable(this.selected)) {
            return false;
        }
        if (this.pending < 0) {
            select(this.selected);
            this.pending = digit;
        } else {
            this.computer.write(this.selected, this.pending * HEX + digit);
            this.changed.add(this.selected);
            move(1);
        }
        return true;
    }

    /// Drops a digit typed for the selected byte.
    void cancel() {
        this.pending = -1;
    }

    // Scrolls the least to bring an address into view
    private void reveal(final int address) {
        if (visible(address)) {
            return;
        }
        if ((this.base - address & ADDRESS_MASK) <= (address - this.base - SHOWN & ADDRESS_MASK)) {
            this.base = address & ROW_MASK;
        } else {
            this.base = (address & ROW_MASK) - (ROWS - 1) * COLUMNS & ROW_MASK;
        }
    }
}
