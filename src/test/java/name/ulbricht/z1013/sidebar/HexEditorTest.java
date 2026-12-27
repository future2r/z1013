package name.ulbricht.z1013.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Z1013;

final class HexEditorTest {

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);
    private final HexEditor editor = new HexEditor(this.computer);

    @Test
    void twoDigitsWriteAByteAndMoveOn() {
        this.editor.show(0x0100);
        assertTrue(this.editor.type('3'));
        assertEquals(3, this.editor.pending());
        assertEquals(0x0100, this.editor.selected());
        assertTrue(this.editor.type('e'));
        assertEquals(0x3E, this.computer.read(0x0100));
        assertTrue(this.editor.changed(0x0100));
        assertEquals(0x0101, this.editor.selected());
        assertEquals(-1, this.editor.pending());
    }

    @Test
    void otherCharactersAndReadOnlyBytesAreRefused() {
        this.editor.show(0x0100);
        assertFalse(this.editor.type('g'));
        assertEquals(-1, this.editor.pending());
        final var rom = this.computer.read(Z1013.MONITOR);
        this.editor.show(Z1013.MONITOR);
        assertFalse(this.editor.type('0'));
        assertEquals(rom, this.computer.read(Z1013.MONITOR));
        // Between the 16 KB of RAM and the video RAM there is no memory
        this.editor.show(0x4000);
        assertFalse(this.editor.type('0'));
    }

    @Test
    void escapeDropsTheFirstDigit() {
        this.editor.show(0x0200);
        this.editor.type('A');
        this.editor.cancel();
        this.editor.type('1');
        this.editor.type('2');
        assertEquals(0x12, this.computer.read(0x0200));
    }

    @Test
    void theVideoRamIsWritable() {
        this.editor.show(Z1013.VIDEO_RAM);
        this.editor.type('2');
        this.editor.type('A');
        assertEquals('*', this.computer.read(Z1013.VIDEO_RAM));
    }

    @Test
    void movingKeepsTheSelectionInView() {
        this.editor.show(0x0100);
        assertEquals(0x0100, this.editor.base());
        this.editor.move(-1);
        assertEquals(0x00FF, this.editor.selected());
        assertEquals(0x00F8, this.editor.base());
        this.editor.move(HexEditor.ROWS * HexEditor.COLUMNS);
        assertEquals(0x017F, this.editor.selected());
        // The selection is now in the last row
        assertEquals(0x0100, this.editor.base());
        assertTrue(this.editor.visible(0x017F));
        assertFalse(this.editor.visible(0x0180));
    }

    @Test
    void addressesWrapAroundTheAddressSpace() {
        this.editor.show(0x0000);
        this.editor.move(-1);
        assertEquals(0xFFFF, this.editor.selected());
        assertEquals(0xFFF8, this.editor.base());
        assertEquals(0x0007, this.editor.address(1, 7));
    }

    @Test
    void followingThePcShowsRowsAboveIt() {
        this.editor.show(0x0100);
        this.editor.setFollowing(true);
        this.editor.follow(0x0120);
        assertEquals(0x0100, this.editor.base());
        this.editor.follow(0xF18D);
        // The row of F18D starts at F188, two rows above it
        assertEquals(0xF178, this.editor.base());
        assertTrue(this.editor.visible(0xF18D));
    }

    @Test
    void choosingAByteEndsFollowingThePc() {
        assertTrue(this.editor.following());
        this.editor.follow(0xF18D);
        this.editor.move(1);
        assertFalse(this.editor.following());
        this.editor.follow(0xF18D);
        assertTrue(this.editor.visible(this.editor.selected()));

        this.editor.setFollowing(true);
        this.editor.scroll(1);
        assertFalse(this.editor.following());
    }

    @Test
    void typingBringsTheSelectedByteIntoView() {
        this.editor.show(0x0100);
        this.editor.setFollowing(true);
        this.editor.follow(0xF18D);
        assertFalse(this.editor.visible(0x0100));
        this.editor.type('3');
        assertTrue(this.editor.visible(0x0100));
        assertFalse(this.editor.following());
        assertEquals(3, this.editor.pending());
    }

    @Test
    void scrollingLeavesTheSelection() {
        this.editor.show(0x0100);
        this.editor.scroll(3);
        assertEquals(0x0118, this.editor.base());
        assertEquals(0x0100, this.editor.selected());
    }

    @Test
    void changesAreForgottenAfterAReset() {
        this.editor.show(0x0100);
        this.editor.type('0');
        this.editor.type('0');
        this.editor.clearChanges();
        assertFalse(this.editor.changed(0x0100));
    }
}
