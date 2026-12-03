package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PioTest {

    private static final int DATA_A = 0;
    private static final int CONTROL_A = 1;
    private static final int DATA_B = 2;
    private static final int CONTROL_B = 3;

    private int inputA = 0xFF;
    private int inputB = 0xFF;
    private final Pio pio = new Pio(() -> this.inputA, () -> this.inputB);

    @Test
    void startsInInputMode() {
        this.inputA = 0x5A;
        assertEquals(1, this.pio.a().mode());
        assertEquals(0x5A, this.pio.read(DATA_A));
        assertEquals(0xFF, this.pio.read(CONTROL_A));
    }

    @Test
    void outputModeReadsTheOutputRegister() {
        this.pio.write(CONTROL_A, 0x0F);
        this.pio.write(DATA_A, 0x42);
        assertEquals(0, this.pio.a().mode());
        assertEquals(0x42, this.pio.read(DATA_A));
    }

    @Test
    void bitModeMixesInputsAndOutputs() {
        // mode 3 followed by the I/O mask, as the monitor programs port B
        this.pio.write(CONTROL_B, 0xCF);
        this.pio.write(CONTROL_B, 0x7F);
        this.pio.write(DATA_B, 0x80);
        this.inputB = 0x0E;
        assertEquals(3, this.pio.b().mode());
        assertEquals(0x7F, this.pio.b().ioMask());
        assertEquals(0x8E, this.pio.read(DATA_B));
    }

    @Test
    void vectorAndInterruptEnable() {
        this.pio.write(CONTROL_A, 0x20);
        this.pio.write(CONTROL_A, 0x83);
        assertEquals(0x20, this.pio.a().vector());
        assertTrue(this.pio.a().interruptEnabled());
        this.pio.write(CONTROL_A, 0x03);
        assertFalse(this.pio.a().interruptEnabled());
    }

    @Test
    void bitModeInterruptOnFallingInput() {
        this.pio.write(CONTROL_B, 0x10);
        this.pio.write(CONTROL_B, 0xCF);
        this.pio.write(CONTROL_B, 0xFF);
        // enabled, OR, active low, mask follows: monitor bit 0 only
        this.pio.write(CONTROL_B, 0x97);
        this.pio.write(CONTROL_B, 0xFE);
        this.pio.poll();
        assertEquals(-1, this.pio.pendingVector());

        this.inputB = 0xFE;
        this.pio.poll();
        assertEquals(0x10, this.pio.pendingVector());
        this.pio.acknowledge();
        assertEquals(-1, this.pio.pendingVector());

        // the condition must end before it interrupts again
        this.pio.poll();
        assertEquals(-1, this.pio.pendingVector());
        this.inputB = 0xFF;
        this.pio.poll();
        this.inputB = 0xFE;
        this.pio.poll();
        assertEquals(0x10, this.pio.pendingVector());
    }

    @Test
    void portAHasPriority() {
        for (final var control : new int[] {CONTROL_A, CONTROL_B}) {
            this.pio.write(control, control == CONTROL_A ? 0x08 : 0x0A);
            this.pio.write(control, 0xCF);
            this.pio.write(control, 0xFF);
            this.pio.write(control, 0x97);
            this.pio.write(control, 0xFE);
        }
        this.inputA = 0xFE;
        this.inputB = 0xFE;
        this.pio.poll();
        assertEquals(0x08, this.pio.pendingVector());
        this.pio.acknowledge();
        assertEquals(0x0A, this.pio.pendingVector());
    }

    @Test
    void resetDisablesInterrupts() {
        this.pio.write(CONTROL_A, 0xCF);
        this.pio.write(CONTROL_A, 0x00);
        this.pio.write(CONTROL_A, 0x83);
        this.pio.reset();
        assertEquals(1, this.pio.a().mode());
        assertEquals(0xFF, this.pio.a().ioMask());
        assertFalse(this.pio.a().interruptEnabled());
    }
}
