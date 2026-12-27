package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

final class KeyboardLayoutTest {

    /// Returns a memory with the monitor's key table, with rows 1 and 2 of no shift and S1 swapped as the 3K BASIC
    /// does.
    ///
    /// @return reads a byte from an address
    static IntUnaryOperator basicKeyTable() {
        final int[] table = {0x10, 0x00, 0x08, 0, 0, 0, 0x60, 0x68, 0x70, 0x78, 0x20, 0x28, 0x58, 0x48, 0x50,
            0x40, 0x30, 0x38};
        final var memory = new int[0x50];
        System.arraycopy(table, 0, memory, 0x35, table.length);
        return address -> memory[address];
    }

    @Test
    void lettersNeedNoShift() {
        assertArrayEquals(new int[] {0}, KeyboardLayout.keysFor('@'));
        assertArrayEquals(new int[] {1}, KeyboardLayout.keysFor('A'));
        assertArrayEquals(new int[] {23}, KeyboardLayout.keysFor('W'));
    }

    @Test
    void shiftLayers() {
        assertArrayEquals(new int[] {Keyboard.S1, 0}, KeyboardLayout.keysFor('X'));
        assertArrayEquals(new int[] {Keyboard.S1, 7}, KeyboardLayout.keysFor('_'));
        assertArrayEquals(new int[] {Keyboard.S1, 8}, KeyboardLayout.keysFor('0'));
        assertArrayEquals(new int[] {Keyboard.S1, 23}, KeyboardLayout.keysFor('?'));
        assertArrayEquals(new int[] {Keyboard.S2, 0}, KeyboardLayout.keysFor('x'));
        assertArrayEquals(new int[] {Keyboard.S2, 7}, KeyboardLayout.keysFor(Keyboard.DELETE));
        assertArrayEquals(new int[] {Keyboard.S2, 9}, KeyboardLayout.keysFor('!'));
        assertArrayEquals(new int[] {Keyboard.S2, 23}, KeyboardLayout.keysFor('/'));
        assertArrayEquals(new int[] {Keyboard.S3, 1}, KeyboardLayout.keysFor('a'));
        assertArrayEquals(new int[] {Keyboard.S3, 23}, KeyboardLayout.keysFor('w'));
    }

    @Test
    void controlCodes() {
        // S4 T clears the screen
        assertArrayEquals(new int[] {Keyboard.S4, 20}, KeyboardLayout.keysFor('\f'));
        // Line feed is a code of its own, not Enter
        assertArrayEquals(new int[] {Keyboard.S4, 18}, KeyboardLayout.keysFor('\n'));
        assertArrayEquals(new int[] {Keyboard.S4, 8}, KeyboardLayout.keysFor((char) 0x00));
        assertArrayEquals(new int[] {Keyboard.S4, 0}, KeyboardLayout.keysFor((char) 0x10));
    }

    @Test
    void rowThreeKeys() {
        assertArrayEquals(new int[] {Keyboard.SPACE}, KeyboardLayout.keysFor(' '));
        assertArrayEquals(new int[] {Keyboard.ENTER}, KeyboardLayout.keysFor('\r'));
        assertArrayEquals(new int[] {Keyboard.LEFT}, KeyboardLayout.keysFor('\b'));
        assertArrayEquals(new int[] {Keyboard.RIGHT}, KeyboardLayout.keysFor('\t'));
    }

    @Test
    void typingFollowsTheKeyTableInMemory() {
        final var memory = basicKeyTable();
        assertArrayEquals(new int[] {13}, KeyboardLayout.keysFor('5', memory));
        assertArrayEquals(new int[] {Keyboard.S1, 13}, KeyboardLayout.keysFor('M', memory));
        assertArrayEquals(new int[] {1}, KeyboardLayout.keysFor('A', memory));
        assertArrayEquals(new int[] {Keyboard.S4, 20}, KeyboardLayout.keysFor('\f', memory));
        assertArrayEquals(new int[] {Keyboard.ENTER}, KeyboardLayout.keysFor('\r', memory));
    }

    @Test
    void withoutTheMonitorsTableTypingUsesTheNormalLayout() {
        assertArrayEquals(new int[] {Keyboard.S1, 13}, KeyboardLayout.keysFor('5', address -> 0));
        assertArrayEquals(new int[] {Keyboard.S1, 13}, KeyboardLayout.keysFor('5', address -> address));
    }

    @Test
    void unknownCharacters() {
        assertEquals(0, KeyboardLayout.keysFor('ä').length);
        assertEquals(0, KeyboardLayout.keysFor((char) 0x1B).length);
    }

    @Test
    void swapCase() {
        assertEquals('a', KeyboardLayout.swapCase('A'));
        assertEquals('Z', KeyboardLayout.swapCase('z'));
        assertEquals('1', KeyboardLayout.swapCase('1'));
        assertEquals('@', KeyboardLayout.swapCase('@'));
    }
}
