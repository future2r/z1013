package name.ulbricht.z1013.disassembler;

/// The names of monitor 2.02: its routines, the calls through `RST 20h` and the cells of its
/// work area from 0000 to 00FF. The names follow the commented listing of the monitor.
public final class Symbols {

    // A name for an address; cells of more than one byte also name the bytes after the first
    private record Symbol(int address, int size, String name) {
    }

    // The calls RST 20h with the number in the byte that follows, 00h to 13h
    private static final String[] CALLS = {
        "OUTCH", "INCH", "PRST7", "INHEX", "INKEY", "INLIN", "OUTHX", "OUTHL", "CSAVE", "CLOAD", "MEM", "WIND",
        "OTHLS", "OUTDP", "OUTSP", "TRANS", "INSTR", "KILL", "HEXUM", "ALFA",
    };

    private static final Symbol[] SYMBOLS = {
        // work area of the monitor
        new Symbol(0x0003, 1, "R20BT"), new Symbol(0x0004, 1, "LAKEY"), new Symbol(0x000B, 2, "BPADR"),
        new Symbol(0x000D, 3, "BPOPC"), new Symbol(0x0013, 2, "DATA"), new Symbol(0x0016, 2, "SOIL"),
        new Symbol(0x001B, 2, "ARG1"), new Symbol(0x001D, 2, "ARG2"), new Symbol(0x001F, 1, "BUFFA"),
        new Symbol(0x0020, 3, "RST20"), new Symbol(0x0023, 2, "ARG3"), new Symbol(0x0025, 2, "SOIL2"),
        new Symbol(0x0027, 1, "KYBTS"), new Symbol(0x002B, 2, "CUPOS"), new Symbol(0x0033, 2, "LSYNC"),
        new Symbol(0x0038, 3, "RST38"), new Symbol(0x0047, 2, "WINDL"), new Symbol(0x0049, 2, "WINDA"),
        new Symbol(0x004B, 2, "WINDE"), new Symbol(0x004D, 14, "REGBR"), new Symbol(0x005B, 2, "REGAF"),
        new Symbol(0x0061, 2, "REGPC"), new Symbol(0x0063, 2, "REGSP"), new Symbol(0x0066, 3, "NMI"),
        new Symbol(0x0069, 1, "NBYTE"), new Symbol(0x006A, 2, "SPADR"), new Symbol(0x006C, 1, "FBANZ"),
        new Symbol(0x0090, 1, "USRSK"), new Symbol(0x00B0, 1, "SYSSK"),
        // routines of the monitor
        new Symbol(0xF000, 1, "INIT"), new Symbol(0xF0E8, 1, "RST1"), new Symbol(0xF130, 1, "INKEY"),
        new Symbol(0xF20C, 1, "INCH"), new Symbol(0xF21B, 1, "OUTCH"), new Symbol(0xF2A5, 1, "PRST7"),
        new Symbol(0xF2B3, 1, "INLIN"), new Symbol(0xF2B9, 1, "INSTR"), new Symbol(0xF2F4, 1, "INHEX"),
        new Symbol(0xF301, 1, "OUTHX"), new Symbol(0xF31A, 1, "OUTHL"), new Symbol(0xF325, 1, "MEM"),
        new Symbol(0xF369, 1, "CSAVE"), new Symbol(0xF3F8, 1, "CLOAD"), new Symbol(0xF50B, 1, "KILL"),
        new Symbol(0xF51D, 1, "TRANS"), new Symbol(0xF5C4, 1, "OUTDP"), new Symbol(0xF5C7, 1, "OTHLS"),
        new Symbol(0xF5CF, 1, "OUTSP"), new Symbol(0xF6B8, 1, "HEXUM"), new Symbol(0xF6C5, 1, "ALFA"),
        new Symbol(0xF6D1, 1, "WIND"),
    };

    private Symbols() {
    }

    /// Returns the name of a monitor call.
    ///
    /// @param number the byte after `RST 20h`
    /// @return its name, such as `OUTCH` for 00h, or an empty string for a number the monitor does
    ///         not know
    static String call(final int number) {
        return number >= 0 && number < CALLS.length ? CALLS[number] : "";
    }

    /// Returns the name of an address.
    ///
    /// @param address the address
    /// @return its name, such as `ARG1`, with an offset for the further bytes of a cell, such as
    ///         `ARG1+1`, or an empty string for an address without a name
    public static String name(final int address) {
        for (final var symbol : SYMBOLS) {
            final var offset = address - symbol.address();
            if (offset >= 0 && offset < symbol.size()) {
                return offset == 0 ? symbol.name() : symbol.name() + "+" + offset;
            }
        }
        return "";
    }
}
