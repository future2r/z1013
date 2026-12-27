package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

final class ProgramTest {

    // The header of a BASIC program from the software archive, followed by its first bytes
    private static final byte[] HEADER = {
        0x00, 0x10, 0x61, 0x18, 0x00, (byte) 0xFF, 0x00, (byte) 0xFF, 0x00, (byte) 0xFF, 0x00, (byte) 0xFF,
        'b', (byte) 0xD3, (byte) 0xD3, (byte) 0xD3,
        'M', 'A', 'S', 'T', 'E', 'R', 'M', 'I', 'N', 'D', ' ', ' ', ' ', ' ', ' ', ' ',
    };

    @Test
    void readsTheHeader() {
        final var file = Arrays.copyOf(HEADER, Program.BLOCK + 0x880);
        file[Program.BLOCK] = 0x12;
        final var program = Program.read(file);
        assertEquals(0x1000, program.start());
        assertEquals(0x1861, program.end());
        assertEquals(0xFF00, program.run());
        assertEquals('b', program.type());
        assertFalse(program.machineCode());
        assertEquals("MASTERMIND", program.name());
        assertEquals(0x862, program.data().length);
        assertEquals(0x12, program.data()[0]);
    }

    @Test
    void shortFileKeepsWhatItHas() {
        final var program = Program.read(Arrays.copyOf(HEADER, Program.BLOCK + 0x10));
        assertEquals(0x100F, program.end());
        assertEquals(0x10, program.data().length);
    }

    @Test
    void recognisesTheHeader() {
        assertTrue(Program.hasHeader(HEADER));
        assertFalse(Program.hasHeader(Arrays.copyOf(HEADER, Program.BLOCK - 1)));
        assertFalse(Program.hasHeader(new byte[Program.BLOCK]));
        assertThrows(IllegalArgumentException.class, () -> Program.read(new byte[Program.BLOCK * 2]));
        assertThrows(IllegalArgumentException.class, () -> Program.read(HEADER));
    }

    @Test
    void writesWholeBlocks() {
        final var data = "HELLO".getBytes(StandardCharsets.US_ASCII);
        final var program = new Program(0x0100, 0x0104, 0x0100, 'C', "HELLO WORLD PROGRAM", data);
        final var file = program.toBytes();
        assertEquals(Program.BLOCK * 2, file.length);
        assertTrue(Program.hasHeader(file));
        final var read = Program.read(file);
        assertEquals(0x0100, read.start());
        assertEquals(0x0104, read.end());
        assertEquals('C', read.type());
        // the name has room for 16 characters
        assertEquals("HELLO WORLD PROG", read.name());
        assertArrayEquals(data, read.data());
    }

    @Test
    void rawImage() {
        final var program = Program.raw(new byte[] {1, 2, 3}, 0x2000, "image.bin");
        assertEquals(0x2002, program.end());
        assertEquals(0x2000, program.run());
        assertTrue(program.machineCode());
        assertThrows(IllegalArgumentException.class, () -> Program.raw(new byte[0], 0, "empty"));
    }

    @Test
    void loadsAndSavesMemory() {
        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        final var program = Program.raw(new byte[] {(byte) 0xC3, 0x00, (byte) 0xF0}, 0x0300, "jump");
        program.load(computer);
        assertEquals(0xC3, computer.read(0x0300));
        final var saved = Program.save(computer, 0x0300, 0x0302, 0x0300, 'C', "jump");
        assertArrayEquals(program.data(), saved.data());
    }

    @Test
    void savingNeedsAnEndAfterTheStart() {
        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        assertEquals(1, Program.save(computer, 0x0200, 0x0200, 0x0200, 'C', "one").data().length);
        assertThrows(IllegalArgumentException.class,
                () -> Program.save(computer, 0x0200, 0x0100, 0x0200, 'C', "typo"));
    }

    @Test
    void addressesWrapAtTheEndOfMemory() {
        final var file = Arrays.copyOf(HEADER, Program.BLOCK * 2);
        // FFFE to 0001: four bytes
        System.arraycopy(new byte[] {(byte) 0xFE, (byte) 0xFF, 0x01, 0x00}, 0, file, 0, 4);
        System.arraycopy(new byte[] {1, 2, 3, 4}, 0, file, Program.BLOCK, 4);
        final var program = Program.read(file);
        assertEquals(4, program.data().length);
        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        program.load(computer);
        assertEquals(3, computer.read(0x0000));
        assertEquals(4, computer.read(0x0001));
    }

    @Test
    void programBeyondTheRamDoesNotFit() {
        final var bytes = new byte[] {1, 2};
        assertTrue(Program.raw(bytes, 0x3FFE, "").fits(new Z1013(RamSize.SIXTEEN_KB)));
        assertFalse(Program.raw(bytes, 0x3FFF, "").fits(new Z1013(RamSize.SIXTEEN_KB)));
        assertTrue(Program.raw(bytes, 0x3FFF, "").fits(new Z1013(RamSize.SIXTY_FOUR_KB)));
    }

    @Test
    void dataMustMatchTheAddresses() {
        assertThrows(IllegalArgumentException.class, () -> new Program(0, 1, 0, 'C', "", new byte[1]));
    }
}
