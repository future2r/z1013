package name.ulbricht.z1013.machine;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.IntStream;

/// A program in the Headersave format (`.z80`), the usual format of Z1013 software archives.
///
/// The file starts with a 32-byte header, followed by the bytes, padded to whole blocks of
/// 32 bytes as on tape:
///
/// | Offset | Contents |
/// |---|---|
/// | 0–1 | start address, little endian |
/// | 2–3 | end address, inclusive |
/// | 4–5 | run address |
/// | 6–11 | free (often the author's mark) |
/// | 12 | type: `C` machine code, `B` and `b` BASIC, others |
/// | 13–15 | `D3 D3 D3`, the mark of the header |
/// | 16–31 | name, padded with spaces |
///
/// @param start the first address
/// @param end the last address, inclusive
/// @param run the address to start the program at
/// @param type the type character
/// @param name the name; a file keeps its first 16 characters
/// @param data the bytes from `start` to `end`
public record Program(int start, int end, int run, char type, String name, byte[] data) {

    /// Size of the header and of a block on tape.
    public static final int BLOCK = 32;

    /// The largest size of a program: the whole address space.
    public static final int MAX_SIZE = 0x10000;

    private static final int TYPE = 12;
    private static final int MARK = 13;
    private static final int MARK_LENGTH = 3;
    private static final byte MARK_BYTE = (byte) 0xD3;
    private static final int NAME = 16;
    private static final int NAME_LENGTH = 16;
    private static final int FREE = 6;
    private static final int ADDRESS_MASK = 0xFFFF;

    /// Checks the addresses and copies the bytes.
    public Program {
        if (data.length != ((end - start) & ADDRESS_MASK) + 1) {
            throw new IllegalArgumentException("data does not match the addresses");
        }
        data = data.clone();
    }

    /// Returns the bytes.
    ///
    /// @return a copy of the bytes from `start` to `end`
    @Override
    public byte[] data() {
        return this.data.clone();
    }

    /// Returns whether the program is machine code, which can be started at its run address.
    ///
    /// @return `true` for type `C`
    public boolean machineCode() {
        return this.type == 'C';
    }

    /// Returns whether a file starts with a Headersave header.
    ///
    /// @param file the contents of the file
    /// @return `true` if the header mark is there
    public static boolean hasHeader(final byte[] file) {
        if (file.length < BLOCK) {
            return false;
        }
        for (var index = MARK; index < MARK + MARK_LENGTH; index++) {
            if (file[index] != MARK_BYTE) {
                return false;
            }
        }
        return true;
    }

    /// Reads a file with a Headersave header. A file shorter than its header says keeps only the
    /// bytes it has.
    ///
    /// @param file the contents of the file
    /// @return the program
    /// @throws IllegalArgumentException if the file has no header
    public static Program read(final byte[] file) {
        if (!hasHeader(file)) {
            throw new IllegalArgumentException("no Headersave header");
        }
        final var start = word(file, 0);
        final var length = Math.min(((word(file, 2) - start) & ADDRESS_MASK) + 1, file.length - BLOCK);
        if (length <= 0) {
            throw new IllegalArgumentException("no data after the header");
        }
        final var name = new String(file, NAME, NAME_LENGTH, StandardCharsets.ISO_8859_1).stripTrailing();
        return new Program(start, (start + length - 1) & ADDRESS_MASK, word(file, 4), (char) (file[TYPE] & 0xFF),
                name, Arrays.copyOfRange(file, BLOCK, BLOCK + length));
    }

    /// Reads a file without header, a plain memory image.
    ///
    /// @param file the contents of the file
    /// @param start the address to load it at
    /// @param name the name, e.g. from the file name
    /// @return the program, run address = start address
    /// @throws IllegalArgumentException if the file is empty or larger than [#MAX_SIZE]
    public static Program raw(final byte[] file, final int start, final String name) {
        if (file.length == 0 || file.length > MAX_SIZE) {
            throw new IllegalArgumentException("file size " + file.length);
        }
        return new Program(start, (start + file.length - 1) & ADDRESS_MASK, start, 'C', name, file);
    }

    /// Writes the program in the Headersave format.
    ///
    /// @return the header and the bytes, padded with zeros to whole blocks
    public byte[] toBytes() {
        final var blocks = (this.data.length + BLOCK - 1) / BLOCK;
        final var file = new byte[BLOCK + blocks * BLOCK];
        putWord(file, 0, this.start);
        putWord(file, 2, this.end);
        putWord(file, 4, this.run);
        Arrays.fill(file, FREE, TYPE, (byte) ' ');
        file[TYPE] = (byte) this.type;
        Arrays.fill(file, MARK, MARK + MARK_LENGTH, MARK_BYTE);
        Arrays.fill(file, NAME, BLOCK, (byte) ' ');
        final var name = this.name.getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(name, 0, file, NAME, Math.min(name.length, NAME_LENGTH));
        System.arraycopy(this.data, 0, file, BLOCK, this.data.length);
        return file;
    }

    /// Writes the program into memory.
    ///
    /// @param bus the memory; addresses wrap at FFFF
    public void load(final Bus bus) {
        for (var index = 0; index < this.data.length; index++) {
            bus.write((this.start + index) & ADDRESS_MASK, this.data[index] & 0xFF);
        }
    }

    /// Returns whether every byte lies in memory that can be written.
    ///
    /// @param computer the computer to load the program into
    /// @return `false` if loading loses bytes, such as those beyond the RAM
    public boolean fits(final Z1013 computer) {
        return IntStream.range(0, this.data.length)
                .allMatch(index -> computer.writable((this.start + index) & ADDRESS_MASK));
    }

    /// Reads a memory area as a program.
    ///
    /// @param bus the memory
    /// @param start the first address
    /// @param end the last address, inclusive
    /// @param run the run address
    /// @param type the type character
    /// @param name the name
    /// @return the program
    /// @throws IllegalArgumentException if the end lies before the start
    public static Program save(final Bus bus, final int start, final int end, final int run, final char type,
            final String name) {
        if (end < start) {
            throw new IllegalArgumentException("end before start");
        }
        final var data = new byte[end - start + 1];
        for (var index = 0; index < data.length; index++) {
            data[index] = (byte) bus.read(start + index);
        }
        return new Program(start, end, run, type, name, data);
    }

    private static int word(final byte[] bytes, final int offset) {
        return bytes[offset] & 0xFF | (bytes[offset + 1] & 0xFF) << 8;
    }

    private static void putWord(final byte[] bytes, final int offset, final int value) {
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >> 8);
    }
}
