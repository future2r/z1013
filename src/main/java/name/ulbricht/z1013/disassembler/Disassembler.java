package name.ulbricht.z1013.disassembler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/// Translates U880 machine code into Zilog mnemonics, including the undocumented instructions
/// (index register halves, `SLL`, the `DDCB` forms that copy the result into a register).
///
/// Numbers are hexadecimal with the suffix `h`, as in `LD A,0Fh` and `JP F000h`. An address with a name
/// of the monitor (`Symbols`) gets it as a comment, as in `CALL F2F4h ; INHEX`. A monitor call is
/// `RST 20h` followed by the number of the call, so `E7 00` is one instruction, `RST 20h ; OUTCH`.
public final class Disassembler {

    /// One disassembled instruction.
    ///
    /// @param address the address of its first byte
    /// @param length the number of bytes, 1 to 4 (2 for a monitor call)
    /// @param text the mnemonic with its operands and a comment with a name
    public record Instruction(int address, int length, String text) {
    }

    private static final String[] REGISTERS = {"B", "C", "D", "E", "H", "L", "(HL)", "A"};
    private static final String[] PAIRS = {"BC", "DE", "HL", "SP"};
    private static final String[] PAIRS_AF = {"BC", "DE", "HL", "AF"};
    private static final String[] CONDITIONS = {"NZ", "Z", "NC", "C", "PO", "PE", "P", "M"};
    private static final String[] ARITHMETIC = {"ADD A,", "ADC A,", "SUB ", "SBC A,", "AND ", "XOR ", "OR ", "CP "};
    private static final String[] ROTATIONS = {"RLC", "RRC", "RL", "RR", "SLA", "SRA", "SLL", "SRL"};
    private static final String[] SINGLE = {"RLCA", "RRCA", "RLA", "RRA", "DAA", "CPL", "SCF", "CCF"};
    private static final String[] INTERRUPT_MODES = {"0", "0", "1", "2", "0", "0", "1", "2"};
    private static final String[][] BLOCK = {
        {"LDI", "CPI", "INI", "OUTI"},
        {"LDD", "CPD", "IND", "OUTD"},
        {"LDIR", "CPIR", "INIR", "OTIR"},
        {"LDDR", "CPDR", "INDR", "OTDR"},
    };
    private static final String[] SPECIAL = {"LD I,A", "LD R,A", "LD A,I", "LD A,R", "RRD", "RLD", "NOP", "NOP"};
    private static final int PREFIX_IX = 0xDD;
    private static final int PREFIX_IY = 0xFD;
    private static final int PREFIX_ED = 0xED;
    private static final int PREFIX_CB = 0xCB;
    private static final int MEMORY = 6;
    private static final int H = 4;
    private static final int L = 5;
    private static final int RST_20 = 0xE7;
    // How far back the search for earlier instructions goes
    private static final int LOOK_BACK = 24;

    private final IntUnaryOperator memory;
    private int start;
    private int pc;
    // "HL", "IX" or "IY", and the displacement of (IX+d) once read
    private String index;
    private String indexedOperand;
    // The first address among the operands, or -1, for its name
    private int target;

    /// Creates a disassembler.
    ///
    /// @param memory reads a byte from an address from 0000 to FFFF
    public Disassembler(final IntUnaryOperator memory) {
        this.memory = memory;
    }

    /// Disassembles the instruction at an address.
    ///
    /// @param address the address
    /// @return the instruction
    Instruction disassemble(final int address) {
        this.start = address & 0xFFFF;
        this.pc = this.start;
        this.index = "HL";
        this.indexedOperand = null;
        this.target = -1;
        var op = next();
        if (op == PREFIX_IX || op == PREFIX_IY) {
            final var following = this.memory.applyAsInt(this.pc) & 0xFF;
            if (following == PREFIX_IX || following == PREFIX_IY || following == PREFIX_ED) {
                // A prefix followed by another prefix acts as a NOP
                return new Instruction(this.start, 1, "NOP*");
            }
            this.index = op == PREFIX_IX ? "IX" : "IY";
            op = next();
        }
        final var text = instruction(op);
        final var name = this.target < 0 ? "" : Symbols.name(this.target);
        return new Instruction(this.start, (this.pc - this.start) & 0xFFFF,
                name.isEmpty() ? text : text + " ; " + name);
    }

    private String instruction(final int op) {
        if (op == RST_20 && !prefixed()) {
            final var number = next();
            final var call = Symbols.call(number);
            return "RST 20h ; " + (call.isEmpty() ? String.format("DB %02Xh", number) : call);
        }
        return switch (op) {
            case PREFIX_CB -> bits();
            case PREFIX_ED -> extended(next());
            default -> main(op);
        };
    }

    /// Disassembles the instructions around an address. The instructions before it are found by
    /// trying start addresses further back until one leads exactly to the address.
    ///
    /// @param address the address, usually the PC
    /// @param before the number of instructions to show before it, if they can be found
    /// @param count the number of instructions in all
    /// @return the instructions in the order of their addresses
    public List<Instruction> around(final int address, final int before, final int count) {
        final var result = new ArrayList<>(before(address, before));
        var current = address;
        while (result.size() < count) {
            final var instruction = disassemble(current);
            result.add(instruction);
            current += instruction.length();
        }
        return result;
    }

    // The last instructions that end right before an address, none if no start address leads to it
    private List<Instruction> before(final int address, final int count) {
        for (var back = LOOK_BACK; back > 0; back--) {
            final var candidate = new ArrayList<Instruction>();
            var current = address - back;
            while (current < address) {
                final var instruction = disassemble(current);
                candidate.add(instruction);
                current += instruction.length();
            }
            if (current == address) {
                return candidate.subList(Math.max(0, candidate.size() - count), candidate.size());
            }
        }
        return List.of();
    }

    // Whether IX or IY takes the place of HL
    private boolean prefixed() {
        return !"HL".equals(this.index);
    }

    private int next() {
        final var value = this.memory.applyAsInt(this.pc) & 0xFF;
        this.pc = (this.pc + 1) & 0xFFFF;
        return value;
    }

    private String byteOperand() {
        return String.format("%02Xh", next());
    }

    private String wordOperand() {
        final var low = next();
        return address(next() << 8 | low);
    }

    private String relative() {
        final var offset = (byte) next();
        return address((this.pc + offset) & 0xFFFF);
    }

    private String address(final int address) {
        if (this.target < 0) {
            this.target = address;
        }
        return String.format("%04Xh", address);
    }

    // (HL), or (IX+d) with the displacement read at its place in the instruction
    private String memoryOperand() {
        if (!prefixed()) {
            return "(HL)";
        }
        if (this.indexedOperand == null) {
            final var displacement = (byte) next();
            this.indexedOperand = String.format("(%s%s%02Xh)", this.index, displacement < 0 ? "-" : "+",
                    Math.abs(displacement));
        }
        return this.indexedOperand;
    }

    // A register; with an index prefix H and L become the halves of IX or IY unless the other
    // operand is (IX+d)
    private String register(final int code, final boolean halves) {
        if (code == MEMORY) {
            return memoryOperand();
        }
        if (halves && prefixed() && (code == H || code == L)) {
            return this.index + (code == H ? "H" : "L");
        }
        return REGISTERS[code];
    }

    private String pair(final int code) {
        return code == 2 ? this.index : PAIRS[code];
    }

    private String pairAf(final int code) {
        return code == 2 ? this.index : PAIRS_AF[code];
    }

    // An operation code has the bits xx yyy zzz, and yyy also splits into pp q
    private String main(final int op) {
        final var x = op >> 6;
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        return switch (x) {
            case 0 -> block0(y, z);
            case 1 -> z == MEMORY && y == MEMORY ? "HALT"
                    : "LD " + register(y, z != MEMORY) + "," + register(z, y != MEMORY);
            case 2 -> ARITHMETIC[y] + register(z, true);
            default -> block3(y, z);
        };
    }

    private String block0(final int y, final int z) {
        final var p = y >> 1;
        final var q = y & 1;
        return switch (z) {
            case 0 -> switch (y) {
                case 0 -> "NOP";
                case 1 -> "EX AF,AF'";
                case 2 -> "DJNZ " + relative();
                case 3 -> "JR " + relative();
                default -> "JR " + CONDITIONS[y - 4] + "," + relative();
            };
            case 1 -> q == 0 ? "LD " + pair(p) + "," + wordOperand() : "ADD " + this.index + "," + pair(p);
            case 2 -> load(p, q);
            case 3 -> (q == 0 ? "INC " : "DEC ") + pair(p);
            case 4 -> "INC " + register(y, true);
            case 5 -> "DEC " + register(y, true);
            case 6 -> {
                final var target = register(y, true);
                yield "LD " + target + "," + byteOperand();
            }
            default -> SINGLE[y];
        };
    }

    private String load(final int p, final int q) {
        if (q == 0) {
            return switch (p) {
                case 0 -> "LD (BC),A";
                case 1 -> "LD (DE),A";
                case 2 -> "LD (" + wordOperand() + ")," + this.index;
                default -> "LD (" + wordOperand() + "),A";
            };
        }
        return switch (p) {
            case 0 -> "LD A,(BC)";
            case 1 -> "LD A,(DE)";
            case 2 -> "LD " + this.index + ",(" + wordOperand() + ")";
            default -> "LD A,(" + wordOperand() + ")";
        };
    }

    private String block3(final int y, final int z) {
        final var p = y >> 1;
        final var q = y & 1;
        return switch (z) {
            case 0 -> "RET " + CONDITIONS[y];
            case 1 -> q == 0 ? "POP " + pairAf(p) : switch (p) {
                case 0 -> "RET";
                case 1 -> "EXX";
                case 2 -> "JP (" + this.index + ")";
                default -> "LD SP," + this.index;
            };
            case 2 -> "JP " + CONDITIONS[y] + "," + wordOperand();
            case 3 -> switch (y) {
                case 0 -> "JP " + wordOperand();
                case 2 -> "OUT (" + byteOperand() + "),A";
                case 3 -> "IN A,(" + byteOperand() + ")";
                case 4 -> "EX (SP)," + this.index;
                case 5 -> "EX DE,HL";
                case 6 -> "DI";
                // 1 is the CB prefix, handled before
                default -> "EI";
            };
            case 4 -> "CALL " + CONDITIONS[y] + "," + wordOperand();
            // The prefixes DD, ED and FD are handled before
            case 5 -> q == 0 ? "PUSH " + pairAf(p) : "CALL " + wordOperand();
            case 6 -> ARITHMETIC[y] + byteOperand();
            default -> String.format("RST %02Xh", y * 8);
        };
    }

    // CB: with an index prefix the displacement comes before the operation code
    private String bits() {
        final String operand;
        final int op;
        if (!prefixed()) {
            op = next();
            operand = REGISTERS[op & 7];
        } else {
            operand = memoryOperand();
            op = next();
        }
        final var x = op >> 6;
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        // Undocumented: DDCB operations other than BIT also copy the result into a register
        final var copy = prefixed() && z != MEMORY && x != 1 ? "," + REGISTERS[z] : "";
        return switch (x) {
            case 0 -> ROTATIONS[y] + " " + operand + copy;
            case 1 -> "BIT " + y + "," + operand;
            case 2 -> "RES " + y + "," + operand + copy;
            default -> "SET " + y + "," + operand + copy;
        };
    }

    // ED; after an index prefix it is not reached
    private String extended(final int op) {
        final var x = op >> 6;
        final var y = (op >> 3) & 7;
        final var z = op & 7;
        final var p = y >> 1;
        final var q = y & 1;
        if (x == 1) {
            return switch (z) {
                case 0 -> y == MEMORY ? "IN (C)" : "IN " + REGISTERS[y] + ",(C)";
                case 1 -> y == MEMORY ? "OUT (C),0" : "OUT (C)," + REGISTERS[y];
                case 2 -> (q == 0 ? "SBC HL," : "ADC HL,") + PAIRS[p];
                case 3 -> q == 0 ? "LD (" + wordOperand() + ")," + PAIRS[p]
                        : "LD " + PAIRS[p] + ",(" + wordOperand() + ")";
                case 4 -> "NEG";
                case 5 -> y == 1 ? "RETI" : "RETN";
                case 6 -> "IM " + INTERRUPT_MODES[y];
                default -> SPECIAL[y];
            };
        }
        if (x == 2 && z <= 3 && y >= 4) {
            return BLOCK[y - 4][z];
        }
        return String.format("DB EDh,%02Xh", op);
    }
}
