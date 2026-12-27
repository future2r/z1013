package name.ulbricht.z1013.machine;

/// The computer: CPU, memory and I/O.
///
/// Memory map: RAM from 0000 (1, 16 or almost 64 KB), video RAM EC00–EFFF, monitor ROM
/// F000–F7FF. Reading where nothing is fitted returns FF, writing there and into the ROM has no
/// effect. The memory keeps its contents across a reset, as on the real machine.
public final class Z1013 implements Bus {

    /// Start of the video RAM: 32 rows of 32 characters.
    public static final int VIDEO_RAM = 0xEC00;

    /// Size of the video RAM in bytes.
    public static final int VIDEO_RAM_SIZE = 0x0400;

    /// Start of the monitor ROM; a reset starts the monitor here.
    public static final int MONITOR = 0xF000;

    // The monitor's tape routines, their arguments (start and end address) and the clock cycles
    // the emulator counts for a copy instead of the seconds of the original
    private static final int CSAVE = 0xF369;
    private static final int CLOAD = 0xF3F8;
    private static final int ARG1 = 0x001B;
    private static final int ARG2 = 0x001D;
    private static final int TAPE_CYCLES = 10;
    private static final int CARRY = 0x01;

    // I/O ports: the PIO at 00–03, the keyboard column latch at 08
    private static final int PIO_DATA_B = 0x02;
    private static final int PIO_LAST_PORT = 0x03;
    private static final int KEYBOARD_COLUMN = 0x08;
    // Nothing is connected to the user port A
    private static final int OPEN = 0xFF;
    // Port B bit 6: tape input
    private static final int TAPE_INPUT = 0x40;
    // Port B bit 7: tape output and sound
    private static final int SOUND = 0x80;

    private final byte[] memory = new byte[0x10000];
    private final Cpu cpu = new Cpu(this);
    private final Keyboard keyboard = new Keyboard(address -> this.memory[address] & 0xFF);
    private final Cassette cassette = new Cassette();
    // Port B: bits 0–3 keyboard rows; bit 6 tape input, bit 7 tape output and sound
    private final Pio pio = new Pio(() -> OPEN,
            () -> this.keyboard.rows() | (this.cassette.level(this.cpu.cycles()) ? TAPE_INPUT : 0));
    private final Tape tape = new Tape();
    private final Speaker speaker = new Speaker();
    private RamSize ramSize;
    private RamSize nextRamSize;

    /// Creates a computer and resets it.
    ///
    /// @param ramSize the amount of RAM
    public Z1013(final RamSize ramSize) {
        this.nextRamSize = ramSize;
        System.arraycopy(Rom.monitor(), 0, this.memory, MONITOR, Rom.MONITOR_SIZE);
        reset();
    }

    /// Presses the reset key: the CPU starts the monitor at F000 and a changed RAM size takes
    /// effect.
    public void reset() {
        this.ramSize = this.nextRamSize;
        this.cpu.reset();
        this.cpu.setPc(MONITOR);
        this.pio.reset();
        updateSpeaker();
    }

    /// Returns the keyboard.
    ///
    /// @return the keyboard
    public Keyboard keyboard() {
        return this.keyboard;
    }

    /// Returns the tape for the monitor commands `L` and `S`.
    ///
    /// @return the tape
    public Tape tape() {
        return this.tape;
    }

    /// Returns the PIO, for the state display.
    ///
    /// @return the PIO
    public Pio pio() {
        return this.pio;
    }

    /// Returns the RAM size in effect.
    ///
    /// @return the RAM size since the last reset
    public RamSize ramSize() {
        return this.ramSize;
    }

    /// Changes the RAM size; it takes effect with the next reset.
    ///
    /// @param size the new RAM size
    public void setRamSize(final RamSize size) {
        this.nextRamSize = size;
    }

    /// Returns the cassette recorder at the tape socket.
    ///
    /// @return the cassette recorder
    public Cassette cassette() {
        return this.cassette;
    }

    /// Returns the speaker on the tape output.
    ///
    /// @return the speaker
    public Speaker speaker() {
        return this.speaker;
    }

    /// Returns the CPU, for the state display and the debugger.
    ///
    /// @return the CPU
    public Cpu cpu() {
        return this.cpu;
    }

    /// Runs the CPU for at least the given number of clock cycles. The last instruction may
    /// overshoot; the caller deducts the cycles actually executed.
    ///
    /// @param cycles the clock cycles to execute
    /// @return the clock cycles executed
    public long run(final long cycles) {
        var executed = 0L;
        while (executed < cycles) {
            var step = step();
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

    // One instruction, or a whole tape routine when a file is chosen for it
    private int step() {
        final var pc = this.cpu.pc();
        if (pc == CLOAD && this.tape.playing()) {
            load();
        } else if (pc == CSAVE && this.tape.recording()) {
            save();
        } else {
            return this.cpu.step();
        }
        // Return to the caller as the routine's RET would, with carry set as on its way out
        final var sp = this.cpu.sp();
        this.cpu.setPc(read(sp) | read((sp + 1) & 0xFFFF) << 8);
        this.cpu.setSp((sp + 2) & 0xFFFF);
        this.cpu.setAf(this.cpu.af() | CARRY);
        return TAPE_CYCLES;
    }

    // CLOAD: blocks of 32 bytes from ARG1 while the block starts at or before ARG2; like the
    // original, each pair of bytes is stored if its first address is not after ARG2. The end
    // of the file ends the loading (the original would wait for the tape).
    private void load() {
        final var end = word(ARG2);
        var address = word(ARG1);
        do {
            for (var offset = 0; offset < Program.BLOCK; offset += 2) {
                final var low = this.tape.read();
                final var high = this.tape.read();
                if (high < 0) {
                    // The last byte of a file of odd length
                    if (low >= 0 && address <= end) {
                        write(address, low);
                    }
                    this.cpu.setHl(address & 0xFFFF);
                    return;
                }
                if (address <= end) {
                    write(address & 0xFFFF, low);
                    write((address + 1) & 0xFFFF, high);
                }
                address += 2;
            }
        } while (address <= end);
        this.cpu.setHl(address & 0xFFFF);
    }

    // CSAVE: blocks of 32 bytes from ARG1 while the block starts at or before ARG2, at least one
    private void save() {
        final var start = word(ARG1);
        final var end = word(ARG2);
        final var length = end >= start ? (end - start) / Program.BLOCK * Program.BLOCK + Program.BLOCK
                : Program.BLOCK;
        final var bytes = new byte[length];
        for (var index = 0; index < length; index++) {
            bytes[index] = (byte) read((start + index) & 0xFFFF);
        }
        this.tape.write(bytes);
        this.cpu.setHl((start + length) & 0xFFFF);
    }

    private int word(final int address) {
        return read(address) | read(address + 1) << 8;
    }

    /// Copies the video RAM.
    ///
    /// @param target receives the 1024 character codes, row by row
    public void copyVideoRam(final byte[] target) {
        System.arraycopy(this.memory, VIDEO_RAM, target, 0, VIDEO_RAM_SIZE);
    }

    @Override
    public int read(final int address) {
        final var rom = address >= MONITOR && address < MONITOR + Rom.MONITOR_SIZE;
        return writable(address) || rom ? this.memory[address] & 0xFF : 0xFF;
    }

    @Override
    public void write(final int address, final int value) {
        if (writable(address)) {
            this.memory[address] = (byte) value;
        }
    }

    @Override
    public int in(final int port) {
        final var number = port & 0xFF;
        if (number == PIO_DATA_B) {
            this.keyboard.markRead();
        }
        return number <= PIO_LAST_PORT ? this.pio.read(number) : 0xFF;
    }

    @Override
    public void out(final int port, final int value) {
        final var number = port & 0xFF;
        if (number <= PIO_LAST_PORT) {
            this.pio.write(number, value);
            if (number >= PIO_DATA_B) {
                updateSpeaker();
            }
        } else if (number == KEYBOARD_COLUMN) {
            this.keyboard.selectColumn(value);
        }
    }

    // The tape output goes to the speaker and the cassette recorder
    private void updateSpeaker() {
        final var high = (this.pio.b().pins() & SOUND) != 0;
        this.speaker.set(this.cpu.cycles(), high);
        this.cassette.output(this.cpu.cycles(), high);
    }

    /// Returns whether an address is writable memory: the RAM or the video RAM.
    ///
    /// @param address the address
    /// @return `false` for the monitor ROM and addresses without memory
    public boolean writable(final int address) {
        return address < this.ramSize.bytes() || address >= VIDEO_RAM && address < MONITOR;
    }
}
