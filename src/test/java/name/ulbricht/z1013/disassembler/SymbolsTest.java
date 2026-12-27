package name.ulbricht.z1013.disassembler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Z1013;

final class SymbolsTest {

    // The table of the monitor routines for RST 20h in the ROM
    private static final int CALL_TABLE = 0xF108;
    private static final int CALLS = 0x14;

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);

    @Test
    void everyCallNamesTheRoutineTheMonitorJumpsTo() {
        for (var number = 0; number < CALLS; number++) {
            final var entry = CALL_TABLE + 2 * number;
            final var routine = this.computer.read(entry) | this.computer.read(entry + 1) << 8;
            assertEquals(Symbols.call(number), Symbols.name(routine), String.format("call %02Xh", number));
        }
    }

    @Test
    void unknownCallsAndAddressesHaveNoName() {
        assertEquals("", Symbols.call(CALLS));
        assertEquals("", Symbols.name(0x1000));
    }

    @Test
    void furtherBytesOfACellNameTheirOffset() {
        assertEquals("REGBR", Symbols.name(0x004D));
        assertEquals("REGBR+13", Symbols.name(0x005A));
        assertEquals("REGAF", Symbols.name(0x005B));
    }
}
