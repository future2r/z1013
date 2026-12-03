package name.ulbricht.z1013;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/// A tape recording as a WAV file, reduced to the two levels the tape input of the Z1013 sees.
///
/// Reading takes PCM files with 8 or 16 bits, any sample rate and any number of channels (the first
/// one counts). The constant level is removed, and a level changes only when the signal crosses
/// an eighth of its peak in the other direction, so noise around zero does not make edges.
/// Writing makes 8-bit mono files.
///
/// @param levels the level of each sample, `true` for high
/// @param rate the samples per second
record Wave(boolean[] levels, int rate) {

    private static final int HEADER = 44;
    private static final int FORMAT_SIZE = 16;
    private static final int PCM = 1;
    private static final int EXTENSIBLE = 0xFFFE;
    private static final int HYSTERESIS = 8;
    private static final int CENTRE = 128;

    /// Reads a WAV file.
    ///
    /// @param bytes the contents of the file
    /// @return the levels of the recording
    /// @throws IllegalArgumentException if it is not a PCM WAV file with 8 or 16 bits
    static Wave read(final byte[] bytes) {
        if (bytes.length < HEADER || !tag(bytes, 0).equals("RIFF") || !tag(bytes, 8).equals("WAVE")) {
            throw new IllegalArgumentException("not a WAV file");
        }
        final var buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        var format = -1;
        var channels = 0;
        var rate = 0;
        var bits = 0;
        var position = 12;
        while (position + 8 <= bytes.length) {
            final var id = tag(bytes, position);
            final var size = buffer.getInt(position + 4);
            final var start = position + 8;
            if (id.equals("data")) {
                if (format != PCM && format != EXTENSIBLE || channels < 1 || rate <= 0
                        || bits != Byte.SIZE && bits != Short.SIZE) {
                    throw new IllegalArgumentException("only PCM with 8 or 16 bits is supported");
                }
                // A size that is too large (as from a recording that was cut off) ends at the end of the file
                final var length = size < 0 ? bytes.length - start : Math.min(size, bytes.length - start);
                return levels(buffer, start, length, channels, bits, rate);
            }
            if (size < 0 || start + size > bytes.length) {
                break;
            }
            if (id.equals("fmt ") && size >= FORMAT_SIZE) {
                format = buffer.getShort(start) & 0xFFFF;
                channels = buffer.getShort(start + 2);
                rate = buffer.getInt(start + 4);
                bits = buffer.getShort(start + 14);
            }
            position = start + size + (size & 1);
        }
        throw new IllegalArgumentException("no sound data");
    }

    private static Wave levels(final ByteBuffer buffer, final int start, final int size, final int channels,
            final int bits, final int rate) {
        final var frameSize = channels * bits / Byte.SIZE;
        final var samples = new int[size / frameSize];
        var sum = 0L;
        for (var index = 0; index < samples.length; index++) {
            final var at = start + index * frameSize;
            samples[index] = bits == Byte.SIZE ? (buffer.get(at) & 0xFF) - CENTRE : buffer.getShort(at);
            sum += samples[index];
        }
        final var mean = samples.length == 0 ? 0 : sum / samples.length;
        var peak = 0L;
        for (final var sample : samples) {
            peak = Math.max(peak, Math.abs(sample - mean));
        }
        final var threshold = peak / HYSTERESIS;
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
        return new Wave(levels, rate);
    }

    /// Writes 8-bit mono samples as a WAV file.
    ///
    /// @param samples the samples, unsigned with 128 as the centre
    /// @param rate the samples per second
    /// @return the contents of the file
    static byte[] write(final byte[] samples, final int rate) {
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
