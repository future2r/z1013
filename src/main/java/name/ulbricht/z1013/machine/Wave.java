package name.ulbricht.z1013.machine;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/// A tape recording as a WAV file, reduced to the two levels the tape input of the Z1013 sees.
///
/// Reading takes PCM files with 8 or 16 bits, any sample rate and any number of channels (the first
/// one counts). The constant level is removed, and a level changes only when the signal crosses
/// an eighth of its peak in the other direction, so noise around zero does not make edges.
/// Writing makes 8-bit mono files.
///
/// @param levels the level of each sample, `true` for high
/// @param rate the samples per second
public record Wave(boolean[] levels, int rate) {

    private static final int HEADER = 44;
    private static final int FORMAT_SIZE = 16;
    private static final int PCM = 1;
    private static final int EXTENSIBLE = 0xFFFE;
    private static final int HYSTERESIS = 8;
    private static final int CENTRE = 128;

    /// The `fmt ` chunk: how the samples are stored.
    private record Format(int encoding, int channels, int rate, int bits) {

        static Format read(final ByteBuffer buffer, final int start) {
            return new Format(buffer.getShort(start) & 0xFFFF, buffer.getShort(start + 2), buffer.getInt(start + 4),
                    buffer.getShort(start + 14));
        }

        boolean supported() {
            return (this.encoding == PCM || this.encoding == EXTENSIBLE)
                    && (this.bits == Byte.SIZE || this.bits == Short.SIZE)
                    && this.channels >= 1 && this.rate > 0;
        }

        int frameSize() {
            return this.channels * this.bits / Byte.SIZE;
        }
    }

    /// Reads a WAV file.
    ///
    /// @param bytes the contents of the file
    /// @return the levels of the recording
    /// @throws IllegalArgumentException if it is not a PCM WAV file with 8 or 16 bits
    public static Wave read(final byte[] bytes) {
        if (bytes.length < HEADER || !tag(bytes, 0).equals("RIFF") || !tag(bytes, 8).equals("WAVE")) {
            throw new IllegalArgumentException("not a WAV file");
        }
        final var buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        Format format = null;
        var position = 12;
        while (position + 8 <= bytes.length) {
            final var id = tag(bytes, position);
            final var size = buffer.getInt(position + 4);
            final var start = position + 8;
            final var available = bytes.length - start;
            if (id.equals("data")) {
                if (format == null || !format.supported()) {
                    throw new IllegalArgumentException("only PCM with 8 or 16 bits is supported");
                }
                // A size that is too large (as from a recording that was cut off) ends at the end of the file
                final var length = size < 0 ? available : Math.min(size, available);
                return new Wave(levels(samples(buffer, start, length, format)), format.rate());
            }
            if (size < 0 || size > available) {
                break;
            }
            if (id.equals("fmt ") && size >= FORMAT_SIZE) {
                format = Format.read(buffer, start);
            }
            position = start + size + (size & 1);
        }
        throw new IllegalArgumentException("no sound data");
    }

    // The samples of the first channel
    private static int[] samples(final ByteBuffer buffer, final int start, final int size, final Format format) {
        final var samples = new int[size / format.frameSize()];
        for (var index = 0; index < samples.length; index++) {
            final var at = start + index * format.frameSize();
            samples[index] = format.bits() == Byte.SIZE ? (buffer.get(at) & 0xFF) - CENTRE : buffer.getShort(at);
        }
        return samples;
    }

    private static boolean[] levels(final int[] samples) {
        final var mean = mean(samples);
        final var threshold = peak(samples, mean) / HYSTERESIS;
        final var levels = new boolean[samples.length];
        var level = false;
        for (var index = 0; index < samples.length; index++) {
            final var sample = samples[index] - mean;
            if (sample > threshold) {
                level = true;
            } else if (sample < -threshold) {
                level = false;
            }
            levels[index] = level;
        }
        return levels;
    }

    private static long mean(final int[] samples) {
        return samples.length == 0 ? 0 : Arrays.stream(samples).asLongStream().sum() / samples.length;
    }

    private static long peak(final int[] samples, final long mean) {
        return Arrays.stream(samples).mapToLong(sample -> Math.abs(sample - mean)).max().orElse(0);
    }

    /// Writes 8-bit mono samples as a WAV file.
    ///
    /// @param samples the samples, unsigned with 128 as the centre
    /// @param rate the samples per second
    /// @return the contents of the file
    public static byte[] write(final byte[] samples, final int rate) {
        final var header = ByteBuffer.allocate(HEADER).order(ByteOrder.LITTLE_ENDIAN);
        header.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(HEADER - 8 + samples.length)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(FORMAT_SIZE).putShort((short) PCM)
                .putShort((short) 1).putInt(rate).putInt(rate).putShort((short) 1).putShort((short) Byte.SIZE)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples.length);
        final var file = new ByteArrayOutputStream(HEADER + samples.length);
        file.writeBytes(header.array());
        file.writeBytes(samples);
        return file.toByteArray();
    }

    /// Returns the length of the recording.
    ///
    /// @return the number of samples
    int length() {
        return this.levels.length;
    }

    /// Returns the level of a sample.
    ///
    /// @param index the sample
    /// @return `true` for high
    boolean level(final int index) {
        return this.levels[index];
    }

    private static String tag(final byte[] bytes, final int offset) {
        return new String(bytes, offset, 4, StandardCharsets.US_ASCII);
    }
}
