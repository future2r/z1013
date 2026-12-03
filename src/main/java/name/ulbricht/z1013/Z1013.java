package name.ulbricht.z1013;

/// The computer: CPU, memory and I/O.
///
/// Memory map: RAM from 0000 (1, 16 or almost 64 KB), video RAM EC00–EFFF, monitor ROM
/// F000–F7FF. Reading where nothing is fitted returns FF, writing there and into the ROM has no
/// effect. The memory keeps its contents across a reset, as on the real machine.
final class Z1013 implements Bus {

    /// Start of the video RAM: 32 rows of 32 characters.
    static final int VIDEO_RAM = 0xEC00;

    /// Size of the video RAM in bytes.
    static final int VIDEO_RAM_SIZE = 0x0400;

    /// Start of the monitor ROM; a reset starts the monitor here.
    static final int MONITOR = 0xF000;

    // I/O ports: the PIO at 00–03, the keyboard column latch at 08
    private static final int PIO_LAST_PORT = 0x03;
    private static final int KEYBOARD_COLUMN = 0x08;
    // Nothing is connected to the user port A
    private static final int OPEN = 0xFF;

    private final byte[] memory = new byte[0x10000];
    private final Cpu cpu = new Cpu(this);
    private final Keyboard keyboard = new Keyboard();
    // Port B: bits 0–3 keyboard rows; bit 6 tape input, bit 7 tape output (not yet emulated)
    private final Pio pio = new Pio(() -> OPEN, this.keyboard::rows);
    private RamSize ramSize;
    private RamSize nextRamSize;

    /// Creates a computer and resets it.
    ///
    /// @param ramSize the amount of RAM
    Z1013(final RamSize ramSize) {
        this.nextRamSize = ramSize;
        System.arraycopy(Rom.monitor(), 0, this.memory, MONITOR, Rom.MONITOR_SIZE);
        reset();
    }

    /// Presses the reset key: the CPU starts the monitor at F000 and a changed RAM size takes
    /// effect.
    void reset() {
        this.ramSize = this.nextRamSize;
        this.cpu.reset();
        this.cpu.setPc(MONITOR);
        this.pio.reset();
    }

    /// Returns the keyboard.
    ///
    /// @return the keyboard
    Keyboard keyboard() {
        return this.keyboard;
    }

    /// Returns the PIO, for the state display.
    ///
    /// @return the PIO
    Pio pio() {
        return this.pio;
    }

    /// Returns the RAM size in effect.
    ///
    /// @return the RAM size since the last reset
    RamSize ramSize() {
        return this.ramSize;
    }

    /// Changes the RAM size; it takes effect with the next reset.
    ///
    /// @param size the new RAM size
    void setRamSize(final RamSize size) {
        this.nextRamSize = size;
    }

    /// Returns the CPU, for the state display and the debugger.
    ///
    /// @return the CPU
    Cpu cpu() {
        return this.cpu;
    }

    /// Runs the CPU for at least the given number of clock cycles. The last instruction may
    /// overshoot; the caller deducts the cycles actually executed.
    ///
    /// @param cycles the clock cycles to execute
    /// @return the clock cycles executed
    long run(final long cycles) {
        var executed = 0L;
        while (executed < cycles) {
            var step = this.cpu.step();
            this.pio.poll();
            final var vector = this.pio.pendingVector();
            if (vector >= 0) {
                final var acknowledge = this.cpu.interrupt(vector);
                if (acknowledge > 0) {
                    this.pio.acknowledge();
                    step += acknowledge;
                }
            }
            this.keyboard.tick(step);
            executed += step;
        }
        return executed;
    }

    /// Copies the video RAM.
    ///
    /// @param target receives the 1024 character codes, row by row
    void copyVideoRam(final byte[] target) {
        System.arraycopy(this.memory, VIDEO_RAM, target, 0, VIDEO_RAM_SIZE);
    }

    @Override
    public int read(final int address) {
        final var rom = address >= MONITOR && address < MONITOR + Rom.MONITOR_SIZE;
        return fitted(address) || rom ? this.memory[address] & 0xFF : 0xFF;
    }

    @Override
    public void write(final int address, final int value) {
        if (fitted(address)) {
            this.memory[address] = (byte) value;
        }
    }

    @Override
    public int in(final int port) {
        final var number = port & 0xFF;
        return number <= PIO_LAST_PORT ? this.pio.read(number) : 0xFF;
    }

    @Override
    public void out(final int port, final int value) {
        final var number = port & 0xFF;
        if (number <= PIO_LAST_PORT) {
            this.pio.write(number, value);
        } else if (number == KEYBOARD_COLUMN) {
            this.keyboard.selectColumn(value);
        }
    }

    // Writable memory: the RAM and the video RAM
    private boolean fitted(final int address) {
        return address < this.ramSize.bytes() || address >= VIDEO_RAM && address < MONITOR;
    }
}
