package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class Z1013Test {

    private static final long ONE_SECOND = 2_000_000;

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);

    private String screenText() {
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        this.computer.copyVideoRam(videoRam);
        final var text = new StringBuilder();
        for (var row = 0; row < Display.CHARACTERS; row++) {
            for (var column = 0; column < Display.CHARACTERS; column++) {
                final var code = videoRam[row * Display.CHARACTERS + column] & 0xFF;
                text.append(code >= 0x20 && code < 0x7F ? (char) code : '.');
            }
            text.append('\n');
        }
        return text.toString();
    }

    @Test
    void monitorGreets() {
        this.computer.run(ONE_SECOND);
        final var text = screenText();
        assertTrue(text.contains("robotron Z 1013/2.02"), text);
        assertTrue(text.contains("#"), text);
    }

    @Test
    void monitorDisplaysMemoryTypedAsCommand() {
        this.computer.run(ONE_SECOND);
        this.computer.keyboard().type("D F000 F007\r");
        while (this.computer.keyboard().typing()) {
            this.computer.run(ONE_SECOND / 10);
        }
        this.computer.run(ONE_SECOND);
        final var text = screenText();
        // the address and the eight bytes, followed by their sum
        assertTrue(text.contains("F000 18 0D 21 4D 00 11 4E 00"), text);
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
}
