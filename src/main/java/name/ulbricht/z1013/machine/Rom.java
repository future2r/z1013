package name.ulbricht.z1013.machine;

import java.io.IOException;
import java.io.UncheckedIOException;

/// The read-only memories of the Z1013, loaded from the module's resources.
public final class Rom {

    /// Size of the monitor ROM in bytes; it is mapped to F000–F7FF.
    public static final int MONITOR_SIZE = 0x800;

    /// Size of the character ROM in bytes: 256 characters of 8 × 8 pixels.
    static final int CHARSET_SIZE = 0x800;

    private Rom() {
    }

    /// Returns the monitor program 2.02 from Riesa.
    ///
    /// @return a new copy of the monitor ROM
    static byte[] monitor() {
        return load("monitor-2.02.bin", MONITOR_SIZE);
    }

    /// Returns the character set, one byte per pixel row, eight rows per character.
    ///
    /// @return a new copy of the character ROM
    public static byte[] charset() {
        return load("charset.bin", CHARSET_SIZE);
    }

    private static byte[] load(final String name, final int size) {
        try (var in = Rom.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + name);
            }
            final var data = in.readAllBytes();
            if (data.length != size) {
                throw new IllegalStateException(name + " has " + data.length + " bytes instead of " + size);
            }
            return data;
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
