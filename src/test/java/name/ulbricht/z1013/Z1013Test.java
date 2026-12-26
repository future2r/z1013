package name.ulbricht.z1013;

import static name.ulbricht.z1013.Computers.ONE_SECOND;
import static name.ulbricht.z1013.Computers.type;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.List;

import org.junit.jupiter.api.Test;

final class Z1013Test {

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);

    private String screenText() {
        return Computers.screenText(this.computer);
    }

    @Test
    void monitorGreets() {
        this.computer.run(ONE_SECOND);
        final var text = screenText();
        assertTrue(text.contains("robotron Z 1013/2.02"), text);
        assertTrue(text.contains("#"), text);
    }

    // Types a monitor command and gives the monitor time to run it
    private void command(final Z1013 target, final String command) {
        type(target, command + "\r");
        target.run(ONE_SECOND / 2);
    }

    @Test
    void monitorDisplaysMemoryTypedAsCommand() {
        this.computer.run(ONE_SECOND);
        command(this.computer, "D F000 F007");
        final var text = screenText();
        // the address and the eight bytes, followed by their sum
        assertTrue(text.contains("F000 18 0D 21 4D 00 11 4E 00"), text);
    }

    @Test
    void helloWorldTypedWithMRunsWithJ() {
        // "Hello, World!" typed in machine code with the monitor
        this.computer.run(ONE_SECOND);
        command(this.computer, "M 100");
        command(this.computer, "E7 02 48 65 6C 6C 6F 2C 20 57 6F 72");
        command(this.computer, "6C 64 21 8D C3 5F F0;");
        command(this.computer, "J 100");
        command(this.computer, "J 100");
        final var text = screenText();
        final var lines = text.lines().map(String::strip).toList();
        // Printed twice, each time followed by the monitor's prompt, without its error mark ?
        assertEquals(2, lines.stream().filter("Hello, World!"::equals).count(), text);
        assertEquals("# J 100", lines.get(lines.indexOf("Hello, World!") + 1), text);
        assertFalse(text.contains("?"), text);
    }

    @Test
    void saveWritesWholeBlocksToTheTapeFile() {
        final var written = new ByteArrayOutputStream();
        this.computer.tape().setOutput(written::writeBytes);
        for (var address = 0x1000; address < 0x1060; address++) {
            this.computer.write(address, address * 7);
        }
        this.computer.run(ONE_SECOND);
        command(this.computer, "S 1000 1045");
        command(this.computer, "S 1050 1050");
        final var bytes = written.toByteArray();
        // three blocks (1000, 1020, 1040), then one block from 1050
        assertEquals(4 * Program.BLOCK, bytes.length);
        for (var index = 0; index < 3 * Program.BLOCK; index++) {
            assertEquals((0x1000 + index) * 7 & 0xFF, bytes[index] & 0xFF);
        }
        assertEquals(0x1050 * 7 & 0xFF, bytes[3 * Program.BLOCK] & 0xFF);
        // back in the monitor
        command(this.computer, "D 1001 1002");
        assertTrue(screenText().contains("1001 07 0E"), screenText());
    }

    @Test
    void loadReadsTheTapeFileAndReturnsToTheMonitor() {
        final var tape = new byte[3 * Program.BLOCK];
        for (var index = 0; index < tape.length; index++) {
            tape[index] = (byte) (index + 1);
        }
        this.computer.tape().setInput(tape);
        this.computer.write(0x2046, 0x55);
        this.computer.run(ONE_SECOND);
        command(this.computer, "L 2000 2045");
        // pairs of bytes are stored up to the end address, as in the original
        for (var index = 0; index <= 0x45; index++) {
            assertEquals(index + 1, this.computer.read(0x2000 + index));
        }
        assertEquals(0x55, this.computer.read(0x2046));
        assertEquals(0, this.computer.tape().remaining());

        command(this.computer, "D 2000 2007");
        assertTrue(screenText().contains("2000 01 02 03 04 05 06 07 08"), screenText());
    }

    @Test
    void loadStoresTheLastByteOfAFileOfOddLength() {
        this.computer.tape().setInput(new byte[] {1, 2, 3});
        this.computer.write(0x2003, 0x55);
        this.computer.run(ONE_SECOND);
        command(this.computer, "L 2000 201F");
        assertEquals(3, this.computer.read(0x2002));
        assertEquals(0x55, this.computer.read(0x2003));
    }

    @Test
    void loadContinuesWhereTheLastOneStopped() {
        final var program = new Program(0x3000, 0x303F, 0x3000, 'C', "TWO", new byte[2 * Program.BLOCK]);
        final var file = program.toBytes();
        file[Program.BLOCK] = 0x11;
        file[2 * Program.BLOCK] = 0x22;
        this.computer.tape().setInput(file);
        this.computer.run(ONE_SECOND);
        command(this.computer, "L 3000 3000");
        command(this.computer, "L 3100 3100");
        // the Headersave header is skipped
        assertEquals(0x11, this.computer.read(0x3000));
        assertEquals(0x22, this.computer.read(0x3100));
    }

    @Test
    void withoutFilesTheOriginalRoutinesRun() {
        this.computer.run(ONE_SECOND);
        type(this.computer, "S 1000 1000\r");
        this.computer.run(ONE_SECOND / 10);
        // the monitor is still busy with the leader tone, inside CSAVE
        final var pc = this.computer.cpu().pc();
        assertTrue(pc >= 0xF369 && pc < 0xF3F8, Integer.toHexString(pc));
    }

    @Test
    void anInterruptMaskOnPortBDoesNotCountAsReadingTheKeyboard() {
        // Port B in bit mode, monitoring bit 5 as the monitor command N does; the program only loops
        this.computer.write(0x1000, 0x18);
        this.computer.write(0x1001, 0xFE);
        this.computer.cpu().setPc(0x1000);
        for (final var control : new int[] {0xCF, 0x7F, 0x17, 0xDF}) {
            this.computer.out(0x03, control);
        }
        this.computer.out(0x08, 1);
        this.computer.keyboard().type("A");
        this.computer.run(ONE_SECOND / 4);
        assertEquals(List.of(1), this.computer.keyboard().pressedKeys());
        // The program reads the rows: then the key goes up
        assertEquals(0x0E, this.computer.in(0x02) & 0x0F);
        this.computer.run(Keyboard.AFTER_READ * 2);
        assertEquals(List.of(), this.computer.keyboard().pressedKeys());
    }

    @Test
    void singleStepStopsAfterOneInstruction() {
        // INC A, INC A, JP F05F with a breakpoint at 0100, then N
        this.computer.run(ONE_SECOND);
        command(this.computer, "M 100");
        command(this.computer, "3C 3C C3 5F F0;");
        command(this.computer, "B 100");
        command(this.computer, "E 100");
        command(this.computer, "N");
        final var pc = this.computer.read(0x61) | this.computer.read(0x62) << 8;
        assertEquals(0x0101, pc, screenText());
        command(this.computer, "N");
        assertEquals(0x02, this.computer.read(0x61), screenText());
    }

    @Test
    void ramEndsAtItsSize() {
        this.computer.write(0x3FFF, 0x12);
        this.computer.write(0x4000, 0x34);
        assertEquals(0x12, this.computer.read(0x3FFF));
        assertEquals(0xFF, this.computer.read(0x4000));
    }

    @Test
    void videoRamIsAlwaysFitted() {
        final var computer = new Z1013(RamSize.ONE_KB);
        computer.write(0x0400, 0x34);
        computer.write(Z1013.VIDEO_RAM, 0x41);
        assertEquals(0xFF, computer.read(0x0400));
        assertEquals(0x41, computer.read(Z1013.VIDEO_RAM));
    }

    @Test
    void monitorIsReadOnly() {
        final var first = this.computer.read(Z1013.MONITOR);
        this.computer.write(Z1013.MONITOR, first ^ 0xFF);
        assertEquals(first, this.computer.read(Z1013.MONITOR));
        assertEquals(0xFF, this.computer.read(0xF800));
    }

    @Test
    void ramSizeChangesWithTheReset() {
        this.computer.setRamSize(RamSize.SIXTY_FOUR_KB);
        assertEquals(RamSize.SIXTEEN_KB, this.computer.ramSize());
        this.computer.reset();
        assertEquals(RamSize.SIXTY_FOUR_KB, this.computer.ramSize());
        this.computer.write(0xEBFF, 0x56);
        assertEquals(0x56, this.computer.read(0xEBFF));
    }

    @Test
    void resetStartsTheMonitorAndKeepsTheMemory() {
        this.computer.run(ONE_SECOND);
        this.computer.write(0x1000, 0x78);
        this.computer.reset();
        assertEquals(Z1013.MONITOR, this.computer.cpu().pc());
        assertEquals(0x78, this.computer.read(0x1000));
    }

    @Test
    void runForOneCycleExecutesOneInstruction() {
        final var before = this.computer.cpu().cycles();
        final var executed = this.computer.run(1);
        // The single step: one instruction of 4 to 23 cycles, and the program counter moved on
        assertEquals(executed, this.computer.cpu().cycles() - before);
        assertTrue(executed >= 4 && executed <= 23, "cycles " + executed);
        assertTrue(this.computer.cpu().pc() != Z1013.MONITOR);
    }
}
