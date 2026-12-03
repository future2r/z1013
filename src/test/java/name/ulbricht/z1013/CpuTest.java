package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/// Behaviour that ZEXDOC and ZEXALL do not cover: timing, interrupts, HALT, R and I/O.
final class CpuTest {

    private final byte[] memory = new byte[0x10000];
    private final List<String> io = new ArrayList<>();
    private final Cpu cpu = new Cpu(new Bus() {
        @Override
        public int read(final int address) {
            return CpuTest.this.memory[address] & 0xFF;
        }

        @Override
        public void write(final int address, final int value) {
            CpuTest.this.memory[address] = (byte) value;
        }

        @Override
        public int in(final int port) {
            CpuTest.this.io.add(String.format("in %04X", port));
            return 0x5A;
        }

        @Override
        public void out(final int port, final int value) {
            CpuTest.this.io.add(String.format("out %04X %02X", port, value));
        }
    });

    private void load(final int address, final int... bytes) {
        for (var offset = 0; offset < bytes.length; offset++) {
            this.memory[address + offset] = (byte) bytes[offset];
        }
    }

    @Test
    void resetState() {
        assertEquals(0, this.cpu.pc());
        assertEquals(0xFFFF, this.cpu.sp());
        assertEquals(0xFFFF, this.cpu.af());
        assertFalse(this.cpu.iff1());
        assertEquals(0, this.cpu.interruptMode());
    }

    @Test
    void clockCycles() {
        // NOP, LD BC,1234, LD A,(IX+5), LD (IY-1),7, CALL 0100, JR NZ (not taken), DJNZ (taken)
        load(0, 0x00, 0x01, 0x34, 0x12, 0xDD, 0x7E, 0x05, 0xFD, 0x36, 0xFF, 0x07, 0xCD, 0x00, 0x01);
        load(0x100, 0xAF, 0x20, 0x10, 0x06, 0x02, 0x10, 0xFE);
        this.cpu.setSp(0x8000);
        final int[] expected = {4, 10, 19, 19, 17, 4, 7, 7, 13, 8};
        for (final var cycles : expected) {
            assertEquals(cycles, this.cpu.step(), String.format("at %04X", this.cpu.pc()));
        }
        assertEquals(108, this.cpu.cycles());
    }

    @Test
    void blockTransferRepeatsTheInstruction() {
        // LDIR copying three bytes: 21 cycles while BC != 0, then 16
        load(0, 0xED, 0xB0);
        load(0x200, 1, 2, 3);
        this.cpu.setHl(0x200);
        this.cpu.setDe(0x300);
        this.cpu.setBc(3);
        assertEquals(21, this.cpu.step());
        assertEquals(0, this.cpu.pc());
        assertEquals(21, this.cpu.step());
        assertEquals(16, this.cpu.step());
        assertEquals(2, this.cpu.pc());
        assertEquals(3, this.memory[0x302]);
        assertEquals(0, this.cpu.bc());
    }

    @Test
    void indexedBitOperationCopiesTheResultIntoARegister() {
        // SET 1,(IX+2),B: undocumented DD CB 02 C8
        load(0, 0xDD, 0xCB, 0x02, 0xC8);
        this.cpu.setIx(0x400);
        this.memory[0x402] = 0x10;
        assertEquals(23, this.cpu.step());
        assertEquals(0x12, this.memory[0x402]);
        assertEquals(0x12, this.cpu.bc() >> 8);
    }

    @Test
    void haltWaitsForAnInterrupt() {
        // IM 1, EI, HALT
        load(0, 0xED, 0x56, 0xFB, 0x76);
        this.cpu.setSp(0x8000);
        this.cpu.step();
        this.cpu.step();
        this.cpu.step();
        assertTrue(this.cpu.halted());
        assertEquals(4, this.cpu.pc());
        assertEquals(4, this.cpu.step());
        assertEquals(4, this.cpu.pc());

        assertEquals(13, this.cpu.interrupt(0xFF));
        assertFalse(this.cpu.halted());
        assertEquals(0x38, this.cpu.pc());
        assertFalse(this.cpu.iff1());
        assertEquals(4, this.memory[0x7FFE]);
    }

    @Test
    void interruptWaitsForTheInstructionAfterEi() {
        // EI, NOP
        load(0, 0xFB, 0x00);
        this.cpu.setSp(0x8000);
        this.cpu.step();
        assertEquals(0, this.cpu.interrupt(0xFF));
        this.cpu.step();
        assertEquals(13, this.cpu.interrupt(0xFF));
    }

    @Test
    void interruptModeTwoReadsTheVectorTable() {
        // LD A,12, LD I,A, IM 2, EI, NOP
        load(0, 0x3E, 0x12, 0xED, 0x47, 0xED, 0x5E, 0xFB, 0x00);
        load(0x1240, 0x34, 0x56);
        this.cpu.setSp(0x8000);
        for (var count = 0; count < 5; count++) {
            this.cpu.step();
        }
        assertEquals(19, this.cpu.interrupt(0x40));
        assertEquals(0x5634, this.cpu.pc());
    }

    @Test
    void retnRestoresTheInterruptFlag() {
        // EI, NOP, then NMI, at 0066 RETN
        load(0, 0xFB, 0x00);
        load(0x66, 0xED, 0x45);
        this.cpu.setSp(0x8000);
        this.cpu.step();
        this.cpu.step();
        assertEquals(11, this.cpu.nmi());
        assertFalse(this.cpu.iff1());
        assertTrue(this.cpu.iff2());
        assertEquals(14, this.cpu.step());
        assertTrue(this.cpu.iff1());
        assertEquals(2, this.cpu.pc());
    }

    @Test
    void refreshRegisterCountsOpcodeFetches() {
        // NOP, LD A,(IX+0) (two fetches), BIT 0,(IX+0) (two fetches), LD A,R: R keeps bit 7
        load(0, 0x00, 0xDD, 0x7E, 0x00, 0xDD, 0xCB, 0x00, 0x46, 0x3E, 0x80, 0xED, 0x4F, 0xED, 0x5F);
        for (var count = 0; count < 3; count++) {
            this.cpu.step();
        }
        assertEquals(5, this.cpu.r());
        this.cpu.step();
        this.cpu.step();
        this.cpu.step();
        assertEquals(0x82, this.cpu.af() >> 8);
    }

    @Test
    void portsCarryTheHighByte() {
        // LD A,12, OUT (34),A, IN A,(56), LD BC,789A, OUT (C),A, IN E,(C)
        load(0, 0x3E, 0x12, 0xD3, 0x34, 0xDB, 0x56, 0x01, 0x9A, 0x78, 0xED, 0x79, 0xED, 0x58);
        for (var count = 0; count < 6; count++) {
            this.cpu.step();
        }
        assertEquals(List.of("out 1234 12", "in 1256", "out 789A 5A", "in 789A"), this.io);
        assertEquals(0x5A, this.cpu.de() & 0xFF);
    }

    @Test
    void decimalAdjustAfterAddition() {
        // LD A,19, ADD A,28, DAA: 19 + 28 = 47
        load(0, 0x3E, 0x19, 0xC6, 0x28, 0x27);
        this.cpu.step();
        this.cpu.step();
        this.cpu.step();
        assertEquals(0x47, this.cpu.af() >> 8);
    }
}
