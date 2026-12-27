package name.ulbricht.z1013.disassembler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HexFormat;

import org.junit.jupiter.api.Test;

final class DisassemblerTest {

    private final byte[] memory = new byte[0x10000];
    private final Disassembler disassembler = new Disassembler(address -> this.memory[address & 0xFFFF] & 0xFF);

    private void assertInstruction(final String code, final String text) {
        final var bytes = HexFormat.of().parseHex(code.replace(" ", ""));
        System.arraycopy(bytes, 0, this.memory, 0x1000, bytes.length);
        final var instruction = this.disassembler.disassemble(0x1000);
        assertEquals(text, instruction.text(), code);
        assertEquals(bytes.length, instruction.length(), code);
    }

    @Test
    void mainInstructions() {
        assertInstruction("00", "NOP");
        assertInstruction("3E 0F", "LD A,0Fh");
        assertInstruction("D3 08", "OUT (08h),A");
        assertInstruction("DB 02", "IN A,(02h)");
        assertInstruction("21 34 12", "LD HL,1234h");
        assertInstruction("22 1B 00", "LD (001Bh),HL ; ARG1");
        assertInstruction("3A 00 EC", "LD A,(EC00h)");
        assertInstruction("76", "HALT");
        assertInstruction("7E", "LD A,(HL)");
        assertInstruction("A8", "XOR B");
        assertInstruction("FE 0F", "CP 0Fh");
        assertInstruction("C3 00 F0", "JP F000h ; INIT");
        assertInstruction("F2 AC F0", "JP P,F0ACh");
        assertInstruction("CD 30 F1", "CALL F130h ; INKEY");
        assertInstruction("EF", "RST 28h");
        assertInstruction("F5", "PUSH AF");
        assertInstruction("08", "EX AF,AF'");
        assertInstruction("E9", "JP (HL)");
    }

    @Test
    void relativeJumps() {
        assertInstruction("20 0A", "JR NZ,100Ch");
        assertInstruction("18 FE", "JR 1000h");
        assertInstruction("10 F0", "DJNZ 0FF2h");
    }

    @Test
    void monitorCallsTakeTheirNumber() {
        assertInstruction("E7 00", "RST 20h ; OUTCH");
        assertInstruction("E7 03", "RST 20h ; INHEX");
        assertInstruction("E7 13", "RST 20h ; ALFA");
        assertInstruction("E7 2A", "RST 20h ; DB 2Ah");
    }

    @Test
    void addressesWithANameGetIt() {
        assertInstruction("2A 1C 00", "LD HL,(001Ch) ; ARG1+1");
        assertInstruction("32 27 00", "LD (0027h),A ; KYBTS");
        assertInstruction("CD F4 F2", "CALL F2F4h ; INHEX");
        assertInstruction("21 00 10", "LD HL,1000h");
    }

    @Test
    void monitorCallsKeepTheFollowingInstructionsInPlace() {
        // INCH, then OUTCH with the character read, then a return
        final var bytes = HexFormat.of().parseHex("E701E700C9");
        System.arraycopy(bytes, 0, this.memory, 0x0100, bytes.length);
        final var lines = this.disassembler.around(0x0102, 1, 3);
        assertEquals("RST 20h ; INCH", lines.get(0).text());
        assertEquals(0x0102, lines.get(1).address());
        assertEquals("RST 20h ; OUTCH", lines.get(1).text());
        assertEquals("RET", lines.get(2).text());
    }

    @Test
    void bitInstructions() {
        assertInstruction("CB 7E", "BIT 7,(HL)");
        assertInstruction("CB 11", "RL C");
        assertInstruction("CB 37", "SLL A");
        assertInstruction("CB C7", "SET 0,A");
    }

    @Test
    void extendedInstructions() {
        assertInstruction("ED B0", "LDIR");
        assertInstruction("ED 52", "SBC HL,DE");
        assertInstruction("ED 5B 1D 00", "LD DE,(001Dh) ; ARG2");
        assertInstruction("ED 56", "IM 1");
        assertInstruction("ED 4D", "RETI");
        assertInstruction("ED 70", "IN (C)");
        assertInstruction("ED 71", "OUT (C),0");
        assertInstruction("ED 57", "LD A,I");
        assertInstruction("ED 00", "DB EDh,00h");
    }

    @Test
    void indexInstructions() {
        assertInstruction("DD 21 00 00", "LD IX,0000h");
        assertInstruction("DD 19", "ADD IX,DE");
        assertInstruction("FD 7E 05", "LD A,(IY+05h)");
        assertInstruction("DD 74 FD", "LD (IX-03h),H");
        assertInstruction("DD 36 02 41", "LD (IX+02h),41h");
        assertInstruction("DD 7C", "LD A,IXH");
        assertInstruction("FD 2E 07", "LD IYL,07h");
        assertInstruction("DD E5", "PUSH IX");
        assertInstruction("DD E9", "JP (IX)");
        assertInstruction("DD EB", "EX DE,HL");
    }

    @Test
    void prefixBeforeAnotherPrefixIsAByteOfItsOwn() {
        this.memory[0x1000] = (byte) 0xDD;
        this.memory[0x1001] = (byte) 0xFD;
        final var instruction = this.disassembler.disassemble(0x1000);
        assertEquals("NOP*", instruction.text());
        assertEquals(1, instruction.length());
    }

    @Test
    void indexBitInstructions() {
        assertInstruction("DD CB 04 46", "BIT 0,(IX+04h)");
        assertInstruction("FD CB FF CE", "SET 1,(IY-01h)");
        assertInstruction("DD CB 01 10", "RL (IX+01h),B");
    }

    @Test
    void everyInstructionHasALength() {
        for (final var prefix : new int[][] {{}, {0xCB}, {0xED}, {0xDD}, {0xFD}, {0xDD, 0xCB, 0x00}}) {
            for (var op = 0; op < 0x100; op++) {
                for (var index = 0; index < prefix.length; index++) {
                    this.memory[0x2000 + index] = (byte) prefix[index];
                }
                this.memory[0x2000 + prefix.length] = (byte) op;
                final var instruction = this.disassembler.disassemble(0x2000);
                assertTrue(instruction.length() >= 1 && instruction.length() <= 4, instruction.toString());
                assertTrue(!instruction.text().isEmpty(), instruction.toString());
            }
        }
    }

    @Test
    void instructionsAroundTheProgramCounter() {
        // the keyboard loop of the monitor
        final var bytes = HexFormat.of().parseHex("3E0FD308DB02E60FFE0F200A3DF2ACF0");
        System.arraycopy(bytes, 0, this.memory, 0xF0AC, bytes.length);
        final var lines = this.disassembler.around(0xF0B2, 3, 6);
        assertEquals(6, lines.size());
        assertEquals(0xF0AC, lines.get(0).address());
        assertEquals("IN A,(02h)", lines.get(2).text());
        assertEquals(0xF0B2, lines.get(3).address());
        assertEquals("AND 0Fh", lines.get(3).text());
        assertEquals("JR NZ,F0C2h", lines.get(5).text());
    }
}
