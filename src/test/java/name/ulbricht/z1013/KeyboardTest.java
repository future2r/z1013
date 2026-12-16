package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

final class KeyboardTest {

    private static final int NO_KEY = 0x0F;

    private final Keyboard keyboard = new Keyboard(_ -> 0);

    // Reads the rows as a program does
    private int readRows() {
        final var rows = this.keyboard.rows();
        this.keyboard.markRead();
        return rows;
    }

    @Test
    void lettersNeedNoShift() {
        assertArrayEquals(new int[] {0}, Keyboard.keysFor('@'));
        assertArrayEquals(new int[] {1}, Keyboard.keysFor('A'));
        assertArrayEquals(new int[] {23}, Keyboard.keysFor('W'));
    }

    @Test
    void shiftLayers() {
        assertArrayEquals(new int[] {Keyboard.S1, 0}, Keyboard.keysFor('X'));
        assertArrayEquals(new int[] {Keyboard.S1, 7}, Keyboard.keysFor('_'));
        assertArrayEquals(new int[] {Keyboard.S1, 8}, Keyboard.keysFor('0'));
        assertArrayEquals(new int[] {Keyboard.S1, 23}, Keyboard.keysFor('?'));
        assertArrayEquals(new int[] {Keyboard.S2, 0}, Keyboard.keysFor('x'));
        assertArrayEquals(new int[] {Keyboard.S2, 7}, Keyboard.keysFor(Keyboard.DELETE));
        assertArrayEquals(new int[] {Keyboard.S2, 9}, Keyboard.keysFor('!'));
        assertArrayEquals(new int[] {Keyboard.S2, 23}, Keyboard.keysFor('/'));
        assertArrayEquals(new int[] {Keyboard.S3, 1}, Keyboard.keysFor('a'));
        assertArrayEquals(new int[] {Keyboard.S3, 23}, Keyboard.keysFor('w'));
    }

    @Test
    void controlCodes() {
        // S4 T clears the screen
        assertArrayEquals(new int[] {Keyboard.S4, 20}, Keyboard.keysFor('\f'));
        // Line feed is a code of its own, not Enter
        assertArrayEquals(new int[] {Keyboard.S4, 18}, Keyboard.keysFor('\n'));
        assertArrayEquals(new int[] {Keyboard.S4, 8}, Keyboard.keysFor((char) 0x00));
        assertArrayEquals(new int[] {Keyboard.S4, 0}, Keyboard.keysFor((char) 0x10));
    }

    @Test
    void rowThreeKeys() {
        assertArrayEquals(new int[] {Keyboard.SPACE}, Keyboard.keysFor(' '));
        assertArrayEquals(new int[] {Keyboard.ENTER}, Keyboard.keysFor('\r'));
        assertArrayEquals(new int[] {Keyboard.LEFT}, Keyboard.keysFor('\b'));
        assertArrayEquals(new int[] {Keyboard.RIGHT}, Keyboard.keysFor('\t'));
    }

    @Test
    void typingFollowsTheKeyTableInMemory() {
        final var memory = new int[0x50];
        // The monitor's table, with rows 1 and 2 of no shift and S1 swapped as the 3K BASIC does
        final int[] table = {0x10, 0x00, 0x08, 0, 0, 0, 0x60, 0x68, 0x70, 0x78, 0x20, 0x28, 0x58, 0x48, 0x50,
            0x40, 0x30, 0x38};
        System.arraycopy(table, 0, memory, 0x35, table.length);
        assertArrayEquals(new int[] {13}, Keyboard.keysFor('5', address -> memory[address]));
        assertArrayEquals(new int[] {Keyboard.S1, 13}, Keyboard.keysFor('M', address -> memory[address]));
        assertArrayEquals(new int[] {1}, Keyboard.keysFor('A', address -> memory[address]));
        assertArrayEquals(new int[] {Keyboard.S4, 20}, Keyboard.keysFor('\f', address -> memory[address]));
        assertArrayEquals(new int[] {Keyboard.ENTER}, Keyboard.keysFor('\r', address -> memory[address]));

        final var keyboard = new Keyboard(address -> memory[address]);
        keyboard.type("5");
        keyboard.tick(1);
        assertEquals(List.of(13), keyboard.pressedKeys());
    }

    @Test
    void withoutTheMonitorsTableTypingUsesTheNormalLayout() {
        assertArrayEquals(new int[] {Keyboard.S1, 13}, Keyboard.keysFor('5', address -> 0));
        assertArrayEquals(new int[] {Keyboard.S1, 13}, Keyboard.keysFor('5', address -> address));
    }

    @Test
    void unknownCharacters() {
        assertEquals(0, Keyboard.keysFor('ä').length);
        assertEquals(0, Keyboard.keysFor((char) 0x1B).length);
    }

    @Test
    void swapCase() {
        assertEquals('a', Keyboard.swapCase('A'));
        assertEquals('Z', Keyboard.swapCase('z'));
        assertEquals('1', Keyboard.swapCase('1'));
        assertEquals('@', Keyboard.swapCase('@'));
    }

    @Test
    void heldKeyPullsItsRowLow() {
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.selectColumn(6);
        assertEquals(NO_KEY, readRows());
        this.keyboard.tick((int) Keyboard.AFTER_READ);
        this.keyboard.set(Keyboard.ENTER, false);
        this.keyboard.selectColumn(7);
        assertEquals(NO_KEY, readRows());
    }

    @Test
    void typedStrokePressesShiftFirst() {
        this.keyboard.type("7");
        assertTrue(this.keyboard.typing());
        this.keyboard.tick(1);
        this.keyboard.selectColumn(0);
        assertEquals(0x07, readRows());
        this.keyboard.selectColumn(7);
        assertEquals(NO_KEY, readRows());

        this.keyboard.tick(40_000);
        assertEquals(0x0D, readRows());
        this.keyboard.selectColumn(0);
        assertEquals(0x07, readRows());

        this.keyboard.tick(80_000);
        assertEquals(NO_KEY, readRows());
        assertTrue(this.keyboard.typing());
        this.keyboard.tick(80_000);
        assertFalse(this.keyboard.typing());
    }

    @Test
    void namesAndPressedKeys() {
        assertEquals("@", Keyboard.keyName(0));
        assertEquals("W", Keyboard.keyName(23));
        assertEquals("S1", Keyboard.keyName(Keyboard.S1));
        assertEquals("ENT", Keyboard.keyName(Keyboard.ENTER));
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.set(1, true);
        assertEquals(List.of(1, Keyboard.ENTER), this.keyboard.pressedKeys());
        this.keyboard.selectColumn(11);
        assertEquals(3, this.keyboard.column());
    }

    @Test
    void strikeQueuesAStrokeAfterTypedText() {
        this.keyboard.type("A");
        this.keyboard.strike(Keyboard.S1, 0);
        assertEquals(List.of(), this.keyboard.pressedKeys());
        this.keyboard.tick(1);
        assertEquals(List.of(1), this.keyboard.pressedKeys());
        // The program reads A
        this.keyboard.selectColumn(1);
        readRows();
        this.keyboard.tick(80_000);
        this.keyboard.tick(80_000);
        this.keyboard.tick(1);
        assertEquals(List.of(Keyboard.S1), this.keyboard.pressedKeys());
        this.keyboard.tick(40_000);
        assertEquals(List.of(0, Keyboard.S1), this.keyboard.pressedKeys());
    }

    @Test
    void strokeStaysDownUntilTheProgramReadsIt() {
        this.keyboard.type("A");
        this.keyboard.tick(1);
        // Long after its time, A is still down: the program has not looked at its column
        this.keyboard.tick(500_000);
        this.keyboard.selectColumn(0);
        assertEquals(NO_KEY, readRows());
        assertEquals(List.of(1), this.keyboard.pressedKeys());
        this.keyboard.selectColumn(1);
        assertEquals(0x0E, readRows());
        // Read, it stays down a little longer for the monitor's second read, then the rest follows
        this.keyboard.tick((int) Keyboard.AFTER_READ - 1);
        assertEquals(0x0E, readRows());
        this.keyboard.tick(1);
        assertEquals(List.of(), this.keyboard.pressedKeys());
        this.keyboard.tick(80_000);
        assertFalse(this.keyboard.typing());
    }

    @Test
    void strokeNeverReadGoesUpAfterTheLongestWait() {
        this.keyboard.type("A");
        this.keyboard.tick(1);
        this.keyboard.tick((int) Keyboard.MAX_WAIT - 2);
        assertEquals(List.of(1), this.keyboard.pressedKeys());
        this.keyboard.tick(1);
        assertEquals(List.of(), this.keyboard.pressedKeys());
    }

    @Test
    void releasedKeyStaysDownUntilTheProgramReadsIt() {
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.set(Keyboard.ENTER, false);
        this.keyboard.tick(500_000);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.tick((int) Keyboard.AFTER_READ - 1);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        assertEquals(NO_KEY, readRows());
        // Never read, it goes up after the longest wait
        this.keyboard.set(Keyboard.SPACE, true);
        this.keyboard.set(Keyboard.SPACE, false);
        this.keyboard.tick((int) Keyboard.MAX_WAIT - 1);
        assertEquals(List.of(Keyboard.SPACE), this.keyboard.pressedKeys());
        this.keyboard.tick(1);
        assertEquals(List.of(), this.keyboard.pressedKeys());
        // Released at once when the window loses the focus
        this.keyboard.set(Keyboard.LEFT, true);
        this.keyboard.set(Keyboard.LEFT, false);
        this.keyboard.release();
        assertEquals(List.of(), this.keyboard.pressedKeys());
    }

    @Test
    void keyReleasedRightAfterTheFirstReadWaitsForTheSecond() {
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        this.keyboard.set(Keyboard.ENTER, false);
        this.keyboard.tick((int) Keyboard.AFTER_READ - 2);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        assertEquals(NO_KEY, readRows());
    }

    @Test
    void keyRepeatedByThePcNeedsNoFurtherRead() {
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.selectColumn(7);
        readRows();
        this.keyboard.tick((int) Keyboard.AFTER_READ);
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.set(Keyboard.ENTER, false);
        assertEquals(List.of(), this.keyboard.pressedKeys());
        // Pressed again it is a new stroke
        this.keyboard.set(Keyboard.ENTER, true);
        this.keyboard.set(Keyboard.ENTER, false);
        assertEquals(List.of(Keyboard.ENTER), this.keyboard.pressedKeys());
    }

    @Test
    void releasingTheHeldKeysLetsTheTypingGoOn() {
        this.keyboard.type("AB");
        this.keyboard.tick(1);
        this.keyboard.set(Keyboard.S1, true);
        this.keyboard.release();
        assertEquals(List.of(1), this.keyboard.pressedKeys());
        assertTrue(this.keyboard.typing());
    }

    @Test
    void clearForgetsTypedText() {
        this.keyboard.set(Keyboard.S1, true);
        this.keyboard.type("ABC");
        this.keyboard.tick(1);
        this.keyboard.clear();
        assertFalse(this.keyboard.typing());
        this.keyboard.selectColumn(0);
        assertEquals(NO_KEY, readRows());
    }
}
