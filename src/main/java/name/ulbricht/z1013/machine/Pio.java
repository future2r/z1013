package name.ulbricht.z1013.machine;

import java.util.function.IntSupplier;

/// The parallel I/O controller U855, the East German clone of the Z80 PIO.
///
/// Each of the two ports has a data and a control register. The control register takes the
/// interrupt vector, the operating mode (0 output, 1 input, 2 bidirectional, 3 bit mode with
/// an I/O mask), the interrupt control word (with an optional mask of the monitored bits) and
/// the interrupt enable word. The handshake lines are not connected on the Z1013, so interrupts
/// only come from the bit mode: when the monitored inputs meet the condition (all or any,
/// active high or low), the port requests an interrupt with its vector; port A has priority.
/// A port does not wait for the `RETI` of its service routine (the CPU does not report it): a routine
/// that enables interrupts early can be interrupted again.
public final class Pio {

    /// One port of the PIO.
    public static final class Port {

        private static final int MODE_OUTPUT = 0;
        private static final int MODE_BIT = 3;

        private final IntSupplier input;
        private int mode = 1;
        private int output;
        private int ioMask = 0xFF;
        private int vector;
        private boolean interruptEnabled;
        private boolean andFunction;
        private boolean activeHigh;
        private int interruptMask = 0xFF;
        private boolean expectIoMask;
        private boolean expectInterruptMask;
        private boolean matched;
        private boolean pending;

        private Port(final IntSupplier input) {
            this.input = input;
        }

        private void reset() {
            this.mode = 1;
            this.output = 0;
            this.ioMask = 0xFF;
            this.interruptEnabled = false;
            this.interruptMask = 0xFF;
            this.expectIoMask = false;
            this.expectInterruptMask = false;
            this.matched = false;
            this.pending = false;
        }

        /// Returns the operating mode.
        ///
        /// @return 0 output, 1 input, 2 bidirectional, 3 bit mode
        public int mode() {
            return this.mode;
        }

        /// Returns the bits programmed as inputs in bit mode.
        ///
        /// @return the I/O mask, a 1 bit is an input
        public int ioMask() {
            return this.ioMask;
        }

        /// Returns the contents of the output register.
        ///
        /// @return the last byte written to the data register
        public int output() {
            return this.output;
        }

        private int readData() {
            final var in = this.input.getAsInt() & 0xFF;
            return switch (this.mode) {
                case MODE_OUTPUT -> this.output;
                case MODE_BIT -> (in & this.ioMask) | (this.output & ~this.ioMask & 0xFF);
                default -> in;
            };
        }

        /// Returns the levels the port drives: the output register in output mode, its bits for
        /// the output pins in bit mode. Pins that are inputs or not driven read high.
        ///
        /// @return the levels of the eight pins
        int pins() {
            return switch (this.mode) {
                case MODE_OUTPUT -> this.output;
                case MODE_BIT -> this.ioMask | (this.output & ~this.ioMask & 0xFF);
                default -> 0xFF;
            };
        }

        private void writeData(final int value) {
            this.output = value;
        }

        private void writeControl(final int value) {
            if (this.expectIoMask) {
                this.ioMask = value;
                this.expectIoMask = false;
                this.matched = false;
            } else if (this.expectInterruptMask) {
                this.interruptMask = value;
                this.expectInterruptMask = false;
                this.matched = false;
            } else if ((value & 1) == 0) {
                this.vector = value;
            } else if ((value & 0x0F) == 0x0F) {
                this.mode = value >> 6;
                this.expectIoMask = this.mode == MODE_BIT;
            } else if ((value & 0x0F) == 0x07) {
                this.interruptEnabled = (value & 0x80) != 0;
                this.andFunction = (value & 0x40) != 0;
                this.activeHigh = (value & 0x20) != 0;
                this.expectInterruptMask = (value & 0x10) != 0;
                if (this.expectInterruptMask) {
                    this.pending = false;
                }
            } else if ((value & 0x0F) == 0x03) {
                this.interruptEnabled = (value & 0x80) != 0;
            }
        }

        // Bit mode: a monitored input (mask bit 0) counts as active when it has the programmed level.
        // The request also waits while interrupts are disabled; nothing is monitored until an announced
        // mask has arrived.
        private void poll() {
            if (this.mode != MODE_BIT || this.expectIoMask || this.expectInterruptMask) {
                return;
            }
            final var monitored = ~this.interruptMask & this.ioMask & 0xFF;
            if (monitored == 0) {
                return;
            }
            final var levels = this.input.getAsInt() & monitored;
            final var active = this.activeHigh ? levels : ~levels & monitored;
            final var match = this.andFunction ? active == monitored : active != 0;
            if (match && !this.matched) {
                this.pending = true;
            }
            this.matched = match;
        }

        private boolean requesting() {
            return this.pending && this.interruptEnabled;
        }
    }

    private final Port a;
    private final Port b;

    /// Creates a PIO.
    ///
    /// @param inputA the levels at the pins of port A
    /// @param inputB the levels at the pins of port B
    Pio(final IntSupplier inputA, final IntSupplier inputB) {
        this.a = new Port(inputA);
        this.b = new Port(inputB);
    }

    /// Resets the PIO: both ports in input mode, output registers cleared, interrupts disabled.
    void reset() {
        this.a.reset();
        this.b.reset();
    }

    /// Returns port A.
    ///
    /// @return port A
    public Port a() {
        return this.a;
    }

    /// Returns port B.
    ///
    /// @return port B
    public Port b() {
        return this.b;
    }

    /// Reads a register.
    ///
    /// @param register 0 data A, 1 control A, 2 data B, 3 control B
    /// @return the byte read; control registers read as FF
    int read(final int register) {
        if ((register & 1) != 0) {
            return 0xFF;
        }
        return (register & 2) == 0 ? this.a.readData() : this.b.readData();
    }

    /// Writes a register.
    ///
    /// @param register 0 data A, 1 control A, 2 data B, 3 control B
    /// @param value the byte
    void write(final int register, final int value) {
        final var port = (register & 2) == 0 ? this.a : this.b;
        if ((register & 1) == 0) {
            port.writeData(value);
        } else {
            port.writeControl(value);
        }
    }

    /// Checks the inputs of both ports for interrupt conditions.
    void poll() {
        this.a.poll();
        this.b.poll();
    }

    /// Returns the vector of the enabled, pending interrupt with the highest priority.
    ///
    /// @return the vector, or -1 if no interrupt is pending
    int pendingVector() {
        if (this.a.requesting()) {
            return this.a.vector;
        }
        return this.b.requesting() ? this.b.vector : -1;
    }

    /// Tells the PIO that the CPU accepted the pending interrupt.
    void acknowledge() {
        if (this.a.requesting()) {
            this.a.pending = false;
        } else {
            this.b.pending = false;
        }
    }
}
