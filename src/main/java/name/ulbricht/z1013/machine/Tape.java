package name.ulbricht.z1013.machine;

import java.util.Arrays;
import java.util.function.Consumer;

/// The tape for the monitor commands `L` and `S`, as files instead of sound.
///
/// When the CPU reaches the monitor's tape routines (`CLOAD` at F3F8, `CSAVE` at F369, also
/// called through the monitor's jump table), the computer copies the bytes directly instead
/// of running the routines; see [Z1013]. The routines only run as in the original while no
/// file is chosen for them.
///
/// A file for `L` is read from its beginning, and each `L` continues where the last one
/// stopped, as on a cassette. A Headersave header (see [Program]) is skipped. A file for `S`
/// receives what each `S` writes, one after the other, in whole blocks of 32 bytes without a
/// header, as on a cassette.
public final class Tape {

    private byte[] input;
    private int position;
    private Consumer<byte[]> output;

    /// Creates a tape without files.
    Tape() {
    }

    /// Chooses the file `L` reads from.
    ///
    /// @param file the contents of the file, or `null` to let `L` run the original routine
    public void setInput(final byte[] file) {
        if (file == null) {
            this.input = null;
        } else if (Program.hasHeader(file)) {
            this.input = Arrays.copyOfRange(file, Program.BLOCK, file.length);
        } else {
            this.input = file.clone();
        }
        this.position = 0;
    }

    /// Chooses where `S` writes to.
    ///
    /// @param output receives the bytes of each `S`, or `null` to let `S` run the original routine
    public void setOutput(final Consumer<byte[]> output) {
        this.output = output;
    }

    /// Returns whether `L` reads from a file.
    ///
    /// @return `true` if a file is chosen
    public boolean playing() {
        return this.input != null;
    }

    /// Returns whether `S` writes to a file.
    ///
    /// @return `true` if a file is chosen
    boolean recording() {
        return this.output != null;
    }

    /// Returns how many bytes `L` has still to read.
    ///
    /// @return the bytes after the current position, 0 without a file
    public int remaining() {
        return this.input == null ? 0 : this.input.length - this.position;
    }

    /// Reads the next byte.
    ///
    /// @return the byte, or -1 at the end of the file
    int read() {
        return remaining() > 0 ? this.input[this.position++] & 0xFF : -1;
    }

    /// Writes the bytes of one `S`.
    ///
    /// @param bytes whole blocks
    void write(final byte[] bytes) {
        this.output.accept(bytes.clone());
    }
}
