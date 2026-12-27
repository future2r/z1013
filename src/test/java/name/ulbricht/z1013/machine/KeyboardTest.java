package name.ulbricht.z1013.machine;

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
    void typingFollowsTheKeyTableInMemory() {
        final var keyboard = new Keyboard(KeyboardLayoutTest.basicKeyTable());
        keyboard.type("5");
        keyboard.tick(1);
        assertEquals(List.of(13), keyboard.pressedKeys());
    }

    @Test
    void heldKeyPullsItsRowLow() {
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.selectColumn(6);
        assertEquals(NO_KEY, readRows());
        this.keyboard.tick((int) Keyboard.AFTER_READ);
        this.keyboard.release(Keyboard.ENTER);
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
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.press(1);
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
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.release(Keyboard.ENTER);
        this.keyboard.tick(500_000);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.tick((int) Keyboard.AFTER_READ - 1);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        assertEquals(NO_KEY, readRows());
    }

    @Test
    void releasedKeyNeverReadGoesUpAfterTheLongestWait() {
        this.keyboard.press(Keyboard.SPACE);
        this.keyboard.release(Keyboard.SPACE);
        this.keyboard.tick((int) Keyboard.MAX_WAIT - 1);
        assertEquals(List.of(Keyboard.SPACE), this.keyboard.pressedKeys());
        this.keyboard.tick(1);
        assertEquals(List.of(), this.keyboard.pressedKeys());
    }

    @Test
    void releasingAllKeysDoesNotWait() {
        this.keyboard.press(Keyboard.LEFT);
        this.keyboard.release(Keyboard.LEFT);
        this.keyboard.releaseAll();
        assertEquals(List.of(), this.keyboard.pressedKeys());
    }

    @Test
    void keyReleasedRightAfterTheFirstReadWaitsForTheSecond() {
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.selectColumn(7);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        this.keyboard.release(Keyboard.ENTER);
        this.keyboard.tick((int) Keyboard.AFTER_READ - 2);
        assertEquals(0x07, readRows());
        this.keyboard.tick(1);
        assertEquals(NO_KEY, readRows());
    }

    @Test
    void keyRepeatedByThePcNeedsNoFurtherRead() {
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.selectColumn(7);
        readRows();
        this.keyboard.tick((int) Keyboard.AFTER_READ);
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.release(Keyboard.ENTER);
        assertEquals(List.of(), this.keyboard.pressedKeys());
        // Pressed again it is a new stroke
        this.keyboard.press(Keyboard.ENTER);
        this.keyboard.release(Keyboard.ENTER);
        assertEquals(List.of(Keyboard.ENTER), this.keyboard.pressedKeys());
    }

    @Test
    void releasingTheHeldKeysLetsTheTypingGoOn() {
        this.keyboard.type("AB");
        this.keyboard.tick(1);
        this.keyboard.press(Keyboard.S1);
        this.keyboard.releaseAll();
        assertEquals(List.of(1), this.keyboard.pressedKeys());
        assertTrue(this.keyboard.typing());
    }

    @Test
    void clearForgetsTypedText() {
        this.keyboard.press(Keyboard.S1);
        this.keyboard.type("ABC");
        this.keyboard.tick(1);
        this.keyboard.clear();
        assertFalse(this.keyboard.typing());
        this.keyboard.selectColumn(0);
        assertEquals(NO_KEY, readRows());
    }
}
