package name.ulbricht.z1013.machine;

/// The U880, the East German clone of the Zilog Z80.
///
/// The emulation covers the whole instruction set including the undocumented instructions
/// (halves of IX and IY, `SLL`, results of `DDCB` copied into a register, the `ED` duplicates),
/// the undocumented flags 3 and 5 and the internal register MEMPTR, which shows in the flags of
/// `BIT n,(HL)`. Timing is counted per instruction in clock cycles (T-states).
///
/// The instructions are decoded by the bit fields of the opcode (`xx yyy zzz`) rather than by a
/// table of 256 cases, so that every method stays small enough for the JIT compiler.
public final class Cpu {

    private static final int C = 0x01;
    private static final int N = 0x02;
    private static final int PV = 0x04;
    private static final int X = 0x08;
    private static final int H = 0x10;
    private static final int Y = 0x20;
    private static final int Z = 0x40;
    private static final int S = 0x80;
    private static final int XY = X | Y;
    private static final int SZP = S | Z | PV;

    // The register that stands for HL while an instruction executes: HL itself, IX after DD, IY after FD
    private static final int HL = 0;
    private static final int IX = 1;
    private static final int IY = 2;

    private static final int[] IM_MODES = {0, 0, 1, 2, 0, 0, 1, 2};

    // Flags S, Z, 5 and 3 of a result; the same with the parity
    private static final int[] SZ53 = new int[256];
    private static final int[] SZ53P = new int[256];

    static {
        for (var i = 0; i < 256; i++) {
            final var flags = (i & (S | XY)) | (i == 0 ? Z : 0);
            SZ53[i] = flags;
            SZ53P[i] = flags | ((Integer.bitCount(i) & 1) == 0 ? PV : 0);
        }
    }

    private final Bus bus;

    private int a;
    private int f;
    private int b;
    private int c;
    private int d;
    private int e;
    private int h;
    private int l;
    private int af2;
    private int bc2;
    private int de2;
    private int hl2;
    private int ix;
    private int iy;
    private int sp;
    private int pc;
    private int i;
    private int r;
    private int memptr;
    private int im;
    private boolean iff1;
    private boolean iff2;
    private boolean halted;
    // Set by EI: no interrupt is accepted before the next instruction has run
    private boolean eiDelay;
    private int index = HL;
    private long cycles;

    /// Creates a CPU in the state after a reset.
    ///
    /// @param bus memory and I/O ports
    Cpu(final Bus bus) {
        this.bus = bus;
        reset();
    }

    /// Resets the CPU: PC, I and R are 0, interrupts are disabled in mode 0. AF and SP are set to
    /// FFFF as after power-on; the other registers keep their values.
    void reset() {
        this.pc = 0;
        this.i = 0;
        this.r = 0;
        this.im = 0;
        this.iff1 = false;
        this.iff2 = false;
        this.halted = false;
        this.eiDelay = false;
        this.a = 0xFF;
        this.f = 0xFF;
        this.sp = 0xFFFF;
    }

    /// Executes one instruction, including all its prefixes. A halted CPU executes one NOP.
    ///
    /// @return the clock cycles the instruction took
    int step() {
        final var start = this.cycles;
        this.eiDelay = false;
        if (this.halted) {
            incrementR();
            this.cycles += 4;
        } else {
            execute(fetchOpcode());
        }
        return (int) (this.cycles - start);
    }

    /// Requests a maskable interrupt. In mode 0 the data byte must be an `RST` instruction, in
    /// mode 2 it is the low byte of the vector address; mode 1 ignores it.
    ///
    /// @param data the byte the interrupting device puts on the data bus
    /// @return the clock cycles of the acknowledge, or 0 if the interrupt is not accepted
    int interrupt(final int data) {
        if (!this.iff1 || this.eiDelay) {
            return 0;
        }
        final var start = this.cycles;
        this.iff1 = false;
        this.iff2 = false;
        this.halted = false;
        incrementR();
        push(this.pc);
        switch (this.im) {
            case 2 -> {
                this.pc = readWord((this.i << 8) | (data & 0xFF));
                this.cycles += 19;
            }
            case 1 -> {
                this.pc = 0x38;
                this.cycles += 13;
            }
            default -> {
                this.pc = data & 0x38;
                this.cycles += 13;
            }
        }
        this.memptr = this.pc;
        return (int) (this.cycles - start);
    }

    /// Returns the clock cycles executed since the CPU was created.
    ///
    /// @return the clock cycles
    public long cycles() {
        return this.cycles;
    }

    /// Returns whether the CPU waits in a `HALT` instruction for an interrupt.
    ///
    /// @return `true` if halted
    public boolean halted() {
        return this.halted;
    }

    /// Returns the program counter.
    ///
    /// @return the 16-bit value
    public int pc() {
        return this.pc;
    }

    void setPc(final int value) {
        this.pc = value & 0xFFFF;
    }

    /// Returns the stack pointer.
    ///
    /// @return the 16-bit value
    public int sp() {
        return this.sp;
    }

    void setSp(final int value) {
        this.sp = value & 0xFFFF;
    }

    /// Returns the accumulator and the flags.
    ///
    /// @return the 16-bit value
    public int af() {
        return (this.a << 8) | this.f;
    }

    void setAf(final int value) {
        this.a = (value >> 8) & 0xFF;
        this.f = value & 0xFF;
    }

    /// Returns the register pair BC.
    ///
    /// @return the 16-bit value
    public int bc() {
        return (this.b << 8) | this.c;
    }

    void setBc(final int value) {
        this.b = (value >> 8) & 0xFF;
        this.c = value & 0xFF;
    }

    /// Returns the register pair DE.
    ///
    /// @return the 16-bit value
    public int de() {
        return (this.d << 8) | this.e;
    }

    void setDe(final int value) {
        this.d = (value >> 8) & 0xFF;
        this.e = value & 0xFF;
    }

    /// Returns the register pair HL.
    ///
    /// @return the 16-bit value
    public int hl() {
        return (this.h << 8) | this.l;
    }

    void setHl(final int value) {
        this.h = (value >> 8) & 0xFF;
        this.l = value & 0xFF;
    }

    /// Returns the index register IX.
    ///
    /// @return the 16-bit value
    public int ix() {
        return this.ix;
    }

    /// Returns the index register IY.
    ///
    /// @return the 16-bit value
    public int iy() {
        return this.iy;
    }

    /// Returns the second register pair AF'.
    ///
    /// @return the 16-bit value
    public int af2() {
        return this.af2;
    }

    /// Returns the second register pair BC'.
    ///
    /// @return the 16-bit value
    public int bc2() {
        return this.bc2;
    }

    /// Returns the second register pair DE'.
    ///
    /// @return the 16-bit value
    public int de2() {
        return this.de2;
    }

    /// Returns the second register pair HL'.
    ///
    /// @return the 16-bit value
    public int hl2() {
        return this.hl2;
    }

    /// Returns the interrupt vector register.
    ///
    /// @return the 8-bit value
    public int i() {
        return this.i;
    }

    /// Returns the refresh register.
    ///
    /// @return the 8-bit value
    public int r() {
        return this.r;
    }

    /// Returns the interrupt mode.
    ///
    /// @return 0, 1 or 2
    public int interruptMode() {
        return this.im;
    }

    /// Returns whether maskable interrupts are enabled.
    ///
    /// @return `true` if they are enabled
    public boolean iff1() {
        return this.iff1;
    }

    // ---- Decoding -------------------------------------------------------------------------------

    // An operation code has the bits xx yyy zzz, and yyy also splits into pp q
    private void execute(final int op) {
        switch (op >> 6) {
            case 0 -> executeBlock0(op);
            case 1 -> executeLoad(op);
            case 2 -> alu((op >> 3) & 7, operand(op & 7));
            default -> executeBlock3(op);
        }
    }

    // 00 yyy zzz: relative jumps, 16-bit loads and arithmetic, INC, DEC, LD r,n, accumulator operations
    private void executeBlock0(final int op) {
        final var y = (op >> 3) & 7;
        final var p = y >> 1;
        switch (op & 7) {
            case 0 -> relative(y);
            case 1 -> {
                if ((y & 1) == 0) {
                    setRp(p, fetchWord());
                    this.cycles += 6;
                } else {
                    setHlx(add16(hlx(), rp(p)));
                    this.cycles += 7;
                }
            }
            case 2 -> indirect(y);
            case 3 -> {
                setRp(p, rp(p) + ((y & 1) == 0 ? 1 : -1));
                this.cycles += 2;
            }
            case 4, 5 -> incDec(y, (op & 1) == 0);
            case 6 -> {
                if (y == 6) {
                    final var address = addrHl();
                    write(address, fetch());
                    this.cycles += this.index == HL ? 6 : 3;
                } else {
                    setReg(y, fetch());
                    this.cycles += 3;
                }
            }
            default -> accumulator(y);
        }
    }

    // 01 yyy zzz: LD r,r' and HALT
    private void executeLoad(final int op) {
        if (op == 0x76) {
            this.halted = true;
            return;
        }
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        if (z == 6) {
            final var address = addrHl();
            setRegPlain(y, read(address));
            this.cycles += 3;
        } else if (y == 6) {
            final var address = addrHl();
            write(address, regPlain(z));
            this.cycles += 3;
        } else {
            setReg(y, reg(z));
        }
    }

    // 11 yyy zzz: returns, jumps, calls, stack, prefixes, immediate arithmetic, RST
    private void executeBlock3(final int op) {
        final var y = (op >> 3) & 7;
        final var p = y >> 1;
        switch (op & 7) {
            case 0 -> {
                this.cycles += 1;
                if (condition(y)) {
                    ret();
                }
            }
            case 1 -> {
                if ((y & 1) == 0) {
                    setRp2(p, pop());
                    this.cycles += 6;
                } else {
                    stackAndExchange(p);
                }
            }
            case 2 -> {
                final var address = fetchTarget();
                if (condition(y)) {
                    this.pc = address;
                }
            }
            case 3 -> misc(y);
            case 4 -> {
                final var address = fetchTarget();
                if (condition(y)) {
                    call(address);
                }
            }
            case 5 -> {
                if ((y & 1) == 0) {
                    push(rp2(p));
                    this.cycles += 7;
                } else {
                    callOrPrefix(p);
                }
            }
            case 6 -> {
                alu(y, fetch());
                this.cycles += 3;
            }
            default -> {
                push(this.pc);
                this.pc = y << 3;
                this.memptr = this.pc;
                this.cycles += 7;
            }
        }
    }

    // CALL nn and the prefixes DD, ED and FD
    private void callOrPrefix(final int p) {
        switch (p) {
            case 0 -> call(fetchTarget());
            case 1 -> executePrefixed(IX);
            case 2 -> executeEd();
            default -> executePrefixed(IY);
        }
    }

    // The address of a jump or a call
    private int fetchTarget() {
        final var address = fetchWord();
        this.memptr = address;
        this.cycles += 6;
        return address;
    }

    // DD and FD: the following instruction uses IX or IY instead of HL; repeated prefixes count
    // as single instructions, only the last one takes effect, ED cancels them
    private void executePrefixed(final int first) {
        var register = first;
        var op = fetchOpcode();
        while (op == 0xDD || op == 0xFD) {
            register = op == 0xDD ? IX : IY;
            op = fetchOpcode();
        }
        if (op == 0xED) {
            executeEd();
            return;
        }
        this.index = register;
        if (op == 0xCB) {
            executeIndexedCb();
        } else {
            execute(op);
        }
        this.index = HL;
    }

    // ---- Block 0 --------------------------------------------------------------------------------

    // NOP  EX AF,AF'  DJNZ d  JR d  JR cc,d
    private void relative(final int y) {
        if (y == 1) {
            exchangeAf();
        } else if (y == 2) {
            this.cycles += 1;
            this.b = (this.b - 1) & 0xFF;
            jumpRelative(this.b != 0);
        } else if (y >= 3) {
            jumpRelative(y == 3 || condition(y - 4));
        }
    }

    private void jumpRelative(final boolean taken) {
        final var offset = (byte) fetch();
        this.cycles += 3;
        if (taken) {
            this.pc = (this.pc + offset) & 0xFFFF;
            this.memptr = this.pc;
            this.cycles += 5;
        }
    }

    // LD (BC),A  LD A,(BC)  LD (DE),A  LD A,(DE)  LD (nn),HL  LD HL,(nn)  LD (nn),A  LD A,(nn)
    private void indirect(final int y) {
        switch (y) {
            case 0, 2 -> {
                final var address = y == 0 ? bc() : de();
                write(address, this.a);
                this.memptr = (this.a << 8) | ((address + 1) & 0xFF);
                this.cycles += 3;
            }
            case 1, 3 -> {
                final var address = y == 1 ? bc() : de();
                this.a = read(address);
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 3;
            }
            case 4 -> {
                final var address = fetchWord();
                writeWord(address, hlx());
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 12;
            }
            case 5 -> {
                final var address = fetchWord();
                setHlx(readWord(address));
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 12;
            }
            case 6 -> {
                final var address = fetchWord();
                write(address, this.a);
                this.memptr = (this.a << 8) | ((address + 1) & 0xFF);
                this.cycles += 9;
            }
            default -> {
                final var address = fetchWord();
                this.a = read(address);
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 9;
            }
        }
    }

    private void incDec(final int y, final boolean increment) {
        if (y == 6) {
            final var address = addrHl();
            final var value = read(address);
            write(address, increment ? inc8(value) : dec8(value));
            this.cycles += 7;
        } else {
            final var value = reg(y);
            setReg(y, increment ? inc8(value) : dec8(value));
        }
    }

    // RLCA RRCA RLA RRA DAA CPL SCF CCF
    private void accumulator(final int y) {
        switch (y) {
            case 0 -> {
                this.a = ((this.a << 1) | (this.a >> 7)) & 0xFF;
                this.f = (this.f & SZP) | (this.a & (XY | C));
            }
            case 1 -> {
                final var carry = this.a & 1;
                this.a = (this.a >> 1) | (carry << 7);
                this.f = (this.f & SZP) | (this.a & XY) | carry;
            }
            case 2 -> {
                final var carry = this.a >> 7;
                this.a = ((this.a << 1) | (this.f & C)) & 0xFF;
                this.f = (this.f & SZP) | (this.a & XY) | carry;
            }
            case 3 -> {
                final var carry = this.a & 1;
                this.a = (this.a >> 1) | ((this.f & C) << 7);
                this.f = (this.f & SZP) | (this.a & XY) | carry;
            }
            case 4 -> daa();
            case 5 -> {
                this.a ^= 0xFF;
                this.f = (this.f & (SZP | C)) | H | N | (this.a & XY);
            }
            case 6 -> this.f = (this.f & SZP) | C | (this.a & XY);
            default -> this.f = (this.f & SZP) | ((this.f & C) != 0 ? H : C) | (this.a & XY);
        }
    }

    private void daa() {
        var correction = 0;
        var carry = this.f & C;
        if ((this.f & H) != 0 || (this.a & 0x0F) > 9) {
            correction = 0x06;
        }
        if (carry != 0 || this.a > 0x99) {
            correction |= 0x60;
            carry = C;
        }
        final int half;
        if ((this.f & N) != 0) {
            half = (this.f & H) != 0 && (this.a & 0x0F) < 6 ? H : 0;
            this.a = (this.a - correction) & 0xFF;
        } else {
            half = (this.a & 0x0F) > 9 ? H : 0;
            this.a = (this.a + correction) & 0xFF;
        }
        this.f = SZ53P[this.a] | (this.f & N) | half | carry;
    }

    // ---- Block 3 --------------------------------------------------------------------------------

    // RET  EXX  JP (HL)  LD SP,HL
    private void stackAndExchange(final int p) {
        switch (p) {
            case 0 -> ret();
            case 1 -> exchangeRegisters();
            case 2 -> this.pc = hlx();
            default -> {
                this.sp = hlx();
                this.cycles += 2;
            }
        }
    }

    // JP nn  CB  OUT (n),A  IN A,(n)  EX (SP),HL  EX DE,HL  DI  EI
    private void misc(final int y) {
        switch (y) {
            case 0 -> this.pc = fetchTarget();
            case 1 -> executeCb();
            case 2 -> {
                final var port = fetch();
                this.bus.out((this.a << 8) | port, this.a);
                this.memptr = (this.a << 8) | ((port + 1) & 0xFF);
                this.cycles += 7;
            }
            case 3 -> {
                final var port = (this.a << 8) | fetch();
                this.a = this.bus.in(port);
                this.memptr = (port + 1) & 0xFFFF;
                this.cycles += 7;
            }
            case 4 -> {
                final var value = readWord(this.sp);
                writeWord(this.sp, hlx());
                setHlx(value);
                this.memptr = value;
                this.cycles += 15;
            }
            case 5 -> {
                final var swap = de();
                setDe(hl());
                setHl(swap);
            }
            case 6 -> {
                this.iff1 = false;
                this.iff2 = false;
            }
            default -> {
                this.iff1 = true;
                this.iff2 = true;
                this.eiDelay = true;
            }
        }
    }

    private void ret() {
        this.pc = pop();
        this.memptr = this.pc;
        this.cycles += 6;
    }

    private void call(final int address) {
        push(this.pc);
        this.pc = address;
        this.cycles += 7;
    }

    private void exchangeRegisters() {
        var swap = bc();
        setBc(this.bc2);
        this.bc2 = swap;
        swap = de();
        setDe(this.de2);
        this.de2 = swap;
        swap = hl();
        setHl(this.hl2);
        this.hl2 = swap;
    }

    private void exchangeAf() {
        final var swap = af();
        setAf(this.af2);
        this.af2 = swap;
    }

    // ---- CB prefix ------------------------------------------------------------------------------

    private void executeCb() {
        final var op = fetchOpcode();
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        if (z == 6) {
            final var address = hl();
            final var value = read(address);
            if (op >> 6 == 1) {
                bit(y, value, this.memptr >> 8);
                this.cycles += 4;
            } else {
                write(address, bitOperation(op, value));
                this.cycles += 7;
            }
        } else {
            final var value = regPlain(z);
            if (op >> 6 == 1) {
                bit(y, value, value);
            } else {
                setRegPlain(z, bitOperation(op, value));
            }
        }
    }

    // DD CB d op and FD CB d op: the displacement comes before the opcode; outside BIT the result
    // also goes into register z unless z is 6
    private void executeIndexedCb() {
        final var offset = (byte) fetch();
        final var op = fetch();
        final var address = (indexRegister() + offset) & 0xFFFF;
        this.memptr = address;
        final var value = read(address);
        if (op >> 6 == 1) {
            bit((op >> 3) & 7, value, address >> 8);
            this.cycles += 12;
        } else {
            final var result = bitOperation(op, value);
            write(address, result);
            if ((op & 7) != 6) {
                setRegPlain(op & 7, result);
            }
            this.cycles += 15;
        }
    }

    // Rotations and shifts, RES, SET (not BIT)
    private int bitOperation(final int op, final int value) {
        final var y = (op >> 3) & 7;
        return switch (op >> 6) {
            case 0 -> rotate(y, value);
            case 2 -> value & ~(1 << y);
            default -> value | (1 << y);
        };
    }

    // RLC RRC RL RR SLA SRA SLL SRL
    private int rotate(final int y, final int value) {
        final int result;
        final int carry;
        switch (y) {
            case 0 -> {
                carry = value >> 7;
                result = (value << 1) | carry;
            }
            case 1 -> {
                carry = value & 1;
                result = (value >> 1) | (carry << 7);
            }
            case 2 -> {
                carry = value >> 7;
                result = (value << 1) | (this.f & C);
            }
            case 3 -> {
                carry = value & 1;
                result = (value >> 1) | ((this.f & C) << 7);
            }
            case 4 -> {
                carry = value >> 7;
                result = value << 1;
            }
            case 5 -> {
                carry = value & 1;
                result = (value >> 1) | (value & 0x80);
            }
            case 6 -> {
                carry = value >> 7;
                result = (value << 1) | 1;
            }
            default -> {
                carry = value & 1;
                result = value >> 1;
            }
        }
        final var masked = result & 0xFF;
        this.f = SZ53P[masked] | carry;
        return masked;
    }

    // Flags 3 and 5 come from the operand for registers, from MEMPTR for (HL) and from the
    // address for (IX+d)
    private void bit(final int y, final int value, final int undocumented) {
        final var result = value & (1 << y);
        this.f = (this.f & C) | H | (undocumented & XY) | (result == 0 ? Z | PV : 0) | (result & S);
    }

    // ---- ED prefix ------------------------------------------------------------------------------

    private void executeEd() {
        final var op = fetchOpcode();
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        if (op >> 6 == 1) {
            executeEdBlock1(y, z);
        } else if (op >> 6 == 2 && y >= 4 && z <= 3) {
            executeBlockTransfer(y, z);
        }
        // all other ED opcodes act as two NOPs
    }

    private void executeEdBlock1(final int y, final int z) {
        final var p = y >> 1;
        switch (z) {
            case 0 -> {
                final var port = bc();
                final var value = this.bus.in(port);
                this.memptr = (port + 1) & 0xFFFF;
                this.f = (this.f & C) | SZ53P[value];
                if (y != 6) {
                    setRegPlain(y, value);
                }
                this.cycles += 4;
            }
            case 1 -> {
                final var port = bc();
                this.bus.out(port, y == 6 ? 0 : regPlain(y));
                this.memptr = (port + 1) & 0xFFFF;
                this.cycles += 4;
            }
            case 2 -> {
                if ((y & 1) == 0) {
                    sbc16(rp(p));
                } else {
                    adc16(rp(p));
                }
                this.cycles += 7;
            }
            case 3 -> {
                final var address = fetchWord();
                if ((y & 1) == 0) {
                    writeWord(address, rp(p));
                } else {
                    setRp(p, readWord(address));
                }
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 12;
            }
            case 4 -> {
                final var value = this.a;
                this.a = 0;
                this.a = sub(value, 0);
            }
            case 5 -> {
                this.iff1 = this.iff2;
                ret();
            }
            case 6 -> this.im = IM_MODES[y];
            default -> executeEdSpecial(y);
        }
    }

    // LD I,A  LD R,A  LD A,I  LD A,R  RRD  RLD, two NOPs
    private void executeEdSpecial(final int y) {
        if (y >= 6) {
            return;
        }
        switch (y) {
            case 0 -> {
                this.i = this.a;
                this.cycles += 1;
            }
            case 1 -> {
                this.r = this.a;
                this.cycles += 1;
            }
            case 2, 3 -> {
                this.a = y == 2 ? this.i : this.r;
                this.f = (this.f & C) | SZ53[this.a] | (this.iff2 ? PV : 0);
                this.cycles += 1;
            }
            default -> {
                final var address = hl();
                final var value = read(address);
                if (y == 4) {
                    write(address, ((this.a << 4) | (value >> 4)) & 0xFF);
                    this.a = (this.a & 0xF0) | (value & 0x0F);
                } else {
                    write(address, ((value << 4) | (this.a & 0x0F)) & 0xFF);
                    this.a = (this.a & 0xF0) | (value >> 4);
                }
                this.f = (this.f & C) | SZ53P[this.a];
                this.memptr = (address + 1) & 0xFFFF;
                this.cycles += 10;
            }
        }
    }

    // LDI CPI INI OUTI (y = 4), LDD … (5), LDIR … (6), LDDR … (7)
    private void executeBlockTransfer(final int y, final int z) {
        final var step = (y & 1) == 0 ? 1 : -1;
        this.cycles += 8;
        final var again = switch (z) {
            case 0 -> ldi(step);
            case 1 -> cpi(step);
            case 2 -> ini(step);
            default -> outi(step);
        };
        if (y >= 6 && again) {
            this.pc = (this.pc - 2) & 0xFFFF;
            this.memptr = (this.pc + 1) & 0xFFFF;
            this.cycles += 5;
        }
    }

    private boolean ldi(final int step) {
        final var value = read(hl());
        write(de(), value);
        setHl(hl() + step);
        setDe(de() + step);
        setBc(bc() - 1);
        final var n = value + this.a;
        this.f = (this.f & (S | Z | C)) | (bc() != 0 ? PV : 0) | (n & X) | ((n << 4) & Y);
        return bc() != 0;
    }

    private boolean cpi(final int step) {
        final var value = read(hl());
        final var result = (this.a - value) & 0xFF;
        setHl(hl() + step);
        setBc(bc() - 1);
        this.memptr = (this.memptr + step) & 0xFFFF;
        this.f = (this.f & C) | N | (SZ53[result] & (S | Z)) | ((this.a ^ value ^ result) & H)
                | (bc() != 0 ? PV : 0);
        final var n = result - ((this.f & H) >> 4);
        this.f |= (n & X) | ((n << 4) & Y);
        return bc() != 0 && result != 0;
    }

    private boolean ini(final int step) {
        final var port = bc();
        final var value = this.bus.in(port);
        this.memptr = (port + step) & 0xFFFF;
        write(hl(), value);
        this.b = (this.b - 1) & 0xFF;
        setHl(hl() + step);
        blockIoFlags(value, value + ((this.c + step) & 0xFF));
        return this.b != 0;
    }

    private boolean outi(final int step) {
        final var value = read(hl());
        this.b = (this.b - 1) & 0xFF;
        final var port = bc();
        this.bus.out(port, value);
        this.memptr = (port + step) & 0xFFFF;
        setHl(hl() + step);
        blockIoFlags(value, value + this.l);
        return this.b != 0;
    }

    private void blockIoFlags(final int value, final int k) {
        this.f = SZ53[this.b] | ((value >> 6) & N) | (k > 0xFF ? H | C : 0) | (SZ53P[(k & 7) ^ this.b] & PV);
    }

    // ---- Arithmetic -----------------------------------------------------------------------------

    // ADD ADC SUB SBC AND XOR OR CP
    private void alu(final int op, final int value) {
        switch (op) {
            case 0 -> add(value, 0);
            case 1 -> add(value, this.f & C);
            case 2 -> this.a = sub(value, 0);
            case 3 -> this.a = sub(value, this.f & C);
            case 4 -> {
                this.a &= value;
                this.f = SZ53P[this.a] | H;
            }
            case 5 -> {
                this.a ^= value;
                this.f = SZ53P[this.a];
            }
            case 6 -> {
                this.a |= value;
                this.f = SZ53P[this.a];
            }
            default -> {
                sub(value, 0);
                this.f = (this.f & ~XY) | (value & XY);
            }
        }
    }

    private void add(final int value, final int carry) {
        final var result = this.a + value + carry;
        this.f = SZ53[result & 0xFF] | ((result >> 8) & C) | ((this.a ^ value ^ result) & H)
                | (((this.a ^ ~value) & (this.a ^ result) & 0x80) >> 5);
        this.a = result & 0xFF;
    }

    // Sets the flags of A - value - carry and returns the result; A stays unchanged
    private int sub(final int value, final int carry) {
        final var result = this.a - value - carry;
        this.f = N | SZ53[result & 0xFF] | ((result >> 8) & C) | ((this.a ^ value ^ result) & H)
                | (((this.a ^ value) & (this.a ^ result) & 0x80) >> 5);
        return result & 0xFF;
    }

    private int inc8(final int value) {
        final var result = (value + 1) & 0xFF;
        this.f = (this.f & C) | SZ53[result] | ((result & 0x0F) == 0 ? H : 0) | (result == 0x80 ? PV : 0);
        return result;
    }

    private int dec8(final int value) {
        final var result = (value - 1) & 0xFF;
        this.f = (this.f & C) | N | SZ53[result] | ((value & 0x0F) == 0 ? H : 0) | (result == 0x7F ? PV : 0);
        return result;
    }

    private int add16(final int value, final int operand) {
        final var result = value + operand;
        this.memptr = (value + 1) & 0xFFFF;
        this.f = (this.f & SZP) | ((result >> 8) & XY) | (((value ^ operand ^ result) >> 8) & H)
                | ((result >> 16) & C);
        return result & 0xFFFF;
    }

    private void adc16(final int operand) {
        final var value = hl();
        final var result = value + operand + (this.f & C);
        this.memptr = (value + 1) & 0xFFFF;
        this.f = ((result >> 8) & (S | XY)) | ((result & 0xFFFF) == 0 ? Z : 0)
                | (((value ^ operand ^ result) >> 8) & H)
                | ((((value ^ ~operand) & (value ^ result)) >> 13) & PV) | ((result >> 16) & C);
        setHl(result);
    }

    private void sbc16(final int operand) {
        final var value = hl();
        final var result = value - operand - (this.f & C);
        this.memptr = (value + 1) & 0xFFFF;
        this.f = N | ((result >> 8) & (S | XY)) | ((result & 0xFFFF) == 0 ? Z : 0)
                | (((value ^ operand ^ result) >> 8) & H)
                | ((((value ^ operand) & (value ^ result)) >> 13) & PV) | ((result >> 16) & C);
        setHl(result);
    }

    private boolean condition(final int cc) {
        final var flag = switch (cc >> 1) {
            case 0 -> Z;
            case 1 -> C;
            case 2 -> PV;
            default -> S;
        };
        return ((this.f & flag) != 0) == ((cc & 1) != 0);
    }

    // ---- Registers ------------------------------------------------------------------------------

    // B C D E H L - A; H and L stand for the halves of IX or IY after a prefix
    private int reg(final int code) {
        return switch (code) {
            case 4 -> this.index == HL ? this.h : indexRegister() >> 8;
            case 5 -> this.index == HL ? this.l : indexRegister() & 0xFF;
            default -> regPlain(code);
        };
    }

    private void setReg(final int code, final int value) {
        switch (code) {
            case 4 -> {
                if (this.index == HL) {
                    this.h = value;
                } else {
                    setIndexRegister((indexRegister() & 0x00FF) | (value << 8));
                }
            }
            case 5 -> {
                if (this.index == HL) {
                    this.l = value;
                } else {
                    setIndexRegister((indexRegister() & 0xFF00) | value);
                }
            }
            default -> setRegPlain(code, value);
        }
    }

    // B C D E H L - A without the substitution by IX or IY
    private int regPlain(final int code) {
        return switch (code) {
            case 0 -> this.b;
            case 1 -> this.c;
            case 2 -> this.d;
            case 3 -> this.e;
            case 4 -> this.h;
            case 5 -> this.l;
            default -> this.a;
        };
    }

    private void setRegPlain(final int code, final int value) {
        switch (code) {
            case 0 -> this.b = value;
            case 1 -> this.c = value;
            case 2 -> this.d = value;
            case 3 -> this.e = value;
            case 4 -> this.h = value;
            case 5 -> this.l = value;
            default -> this.a = value;
        }
    }

    // BC DE HL SP
    private int rp(final int code) {
        return switch (code) {
            case 0 -> bc();
            case 1 -> de();
            case 2 -> hlx();
            default -> this.sp;
        };
    }

    private void setRp(final int code, final int value) {
        switch (code) {
            case 0 -> setBc(value);
            case 1 -> setDe(value);
            case 2 -> setHlx(value);
            default -> this.sp = value & 0xFFFF;
        }
    }

    // BC DE HL AF
    private int rp2(final int code) {
        return code == 3 ? af() : rp(code);
    }

    private void setRp2(final int code, final int value) {
        if (code == 3) {
            setAf(value);
        } else {
            setRp(code, value);
        }
    }

    private int indexRegister() {
        return this.index == IX ? this.ix : this.iy;
    }

    private void setIndexRegister(final int value) {
        if (this.index == IX) {
            this.ix = value & 0xFFFF;
        } else {
            this.iy = value & 0xFFFF;
        }
    }

    // HL, IX or IY
    private int hlx() {
        return this.index == HL ? hl() : indexRegister();
    }

    private void setHlx(final int value) {
        if (this.index == HL) {
            setHl(value);
        } else {
            setIndexRegister(value);
        }
    }

    // The address of (HL), or of (IX+d) and (IY+d), whose displacement is read here
    private int addrHl() {
        if (this.index == HL) {
            return hl();
        }
        final var offset = (byte) fetch();
        final var address = (indexRegister() + offset) & 0xFFFF;
        this.memptr = address;
        this.cycles += 8;
        return address;
    }

    // Operand of the arithmetic group: a register or (HL)
    private int operand(final int code) {
        if (code == 6) {
            final var address = addrHl();
            this.cycles += 3;
            return read(address);
        }
        return reg(code);
    }

    // ---- Memory ---------------------------------------------------------------------------------

    private int fetchOpcode() {
        final var op = this.bus.read(this.pc);
        this.pc = (this.pc + 1) & 0xFFFF;
        incrementR();
        this.cycles += 4;
        return op;
    }

    private int fetch() {
        final var value = this.bus.read(this.pc);
        this.pc = (this.pc + 1) & 0xFFFF;
        return value;
    }

    private int fetchWord() {
        final var low = fetch();
        return low | (fetch() << 8);
    }

    private void incrementR() {
        this.r = (this.r & 0x80) | ((this.r + 1) & 0x7F);
    }

    private int read(final int address) {
        return this.bus.read(address & 0xFFFF);
    }

    private void write(final int address, final int value) {
        this.bus.write(address & 0xFFFF, value & 0xFF);
    }

    private int readWord(final int address) {
        return read(address) | (read(address + 1) << 8);
    }

    private void writeWord(final int address, final int value) {
        write(address, value);
        write(address + 1, value >> 8);
    }

    private void push(final int value) {
        this.sp = (this.sp - 1) & 0xFFFF;
        write(this.sp, value >> 8);
        this.sp = (this.sp - 1) & 0xFFFF;
        write(this.sp, value);
    }

    private int pop() {
        final var value = readWord(this.sp);
        this.sp = (this.sp + 2) & 0xFFFF;
        return value;
    }
}
