package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/// Runs the instruction set exercisers ZEXDOC and ZEXALL as CP/M programs. Each takes several
/// billion clock cycles, so they only run with the Maven profile `zex`.
@Tag("zex")
final class ZexTest {

    private static final int BDOS = 0x0005;
    private static final int TPA = 0x0100;
    private static final int STACK = 0xF000;

    @Test
    void documentedFlags() throws IOException {
        check(run("zexdoc.com"));
    }

    @Test
    void allFlags() throws IOException {
        check(run("zexall.com"));
    }

    private static void check(final String output) {
        assertTrue(output.contains("Tests complete"), output);
        assertFalse(output.contains("ERROR"), output);
    }

    private static String run(final String name) throws IOException {
        final var memory = new byte[0x10000];
        try (var in = ZexTest.class.getResourceAsStream("zex/" + name)) {
            assertNotNull(in, name);
            final var program = in.readAllBytes();
            System.arraycopy(program, 0, memory, TPA, program.length);
        }
        // BDOS entry: RET; the word at 0006 is the top of the memory, the programs put their stack there
        memory[BDOS] = (byte) 0xC9;
        memory[BDOS + 1] = (byte) STACK;
        memory[BDOS + 2] = (byte) (STACK >> 8);

        final var cpu = new Cpu(new Bus() {
            @Override
            public int read(final int address) {
                return memory[address] & 0xFF;
            }

            @Override
            public void write(final int address, final int value) {
                memory[address] = (byte) value;
            }

            @Override
            public int in(final int port) {
                return 0xFF;
            }

            @Override
            public void out(final int port, final int value) {
                // no devices
            }
        });
        cpu.setPc(TPA);
        cpu.setSp(STACK);

        final var output = new StringBuilder();
        while (cpu.pc() != 0) {
            if (cpu.pc() == BDOS) {
                bdos(cpu, memory, output);
            }
            cpu.step();
        }
        return output.toString();
    }

    // Function 2 prints the character in E, function 9 the string at DE up to '$'
    private static void bdos(final Cpu cpu, final byte[] memory, final StringBuilder output) {
        switch (cpu.bc() & 0xFF) {
            case 2 -> output.append((char) (cpu.de() & 0xFF));
            case 9 -> {
                for (var address = cpu.de(); memory[address] != '$'; address = (address + 1) & 0xFFFF) {
                    output.append((char) memory[address]);
                }
            }
            default -> throw new IllegalStateException("BDOS function " + (cpu.bc() & 0xFF));
        }
    }
}
