package name.ulbricht.z1013.files;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/// A minimal PNG encoder: 8-bit RGB, no filter, one compressed data chunk.
public final class Png {

    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    // Bit depth 8, colour type 2 (RGB), standard compression, filter and no interlace
    private static final byte[] FORMAT = {8, 2, 0, 0, 0};

    private Png() {
    }

    /// Encodes a picture, each pixel enlarged to a square.
    ///
    /// @param argb the pixels, row by row; the alpha channel is ignored
    /// @param width the width in pixels
    /// @param height the height in pixels
    /// @param factor how many times each pixel is enlarged in both directions
    /// @return the bytes of the PNG file
    public static byte[] encode(final int[] argb, final int width, final int height, final int factor) {
        try {
            final var header = new ByteArrayOutputStream();
            final var data = new DataOutputStream(header);
            data.writeInt(width * factor);
            data.writeInt(height * factor);
            data.write(FORMAT);

            final var png = new ByteArrayOutputStream();
            png.write(SIGNATURE);
            chunk(png, "IHDR", header.toByteArray());
            chunk(png, "IDAT", compressedRows(argb, width, height, factor));
            chunk(png, "IEND", new byte[0]);
            return png.toByteArray();
        } catch (final IOException e) {
            // Streams in memory do not fail
            throw new UncheckedIOException(e);
        }
    }

    // Each row begins with the number of its filter, 0 for none
    private static byte[] compressedRows(final int[] argb, final int width, final int height, final int factor)
            throws IOException {
        final var compressed = new ByteArrayOutputStream();
        try (var deflater = new DeflaterOutputStream(compressed)) {
            final var row = new byte[1 + width * factor * 3];
            for (var y = 0; y < height; y++) {
                var index = 1;
                for (var x = 0; x < width; x++) {
                    final var pixel = argb[y * width + x];
                    for (var copy = 0; copy < factor; copy++) {
                        row[index++] = (byte) (pixel >> 16);
                        row[index++] = (byte) (pixel >> 8);
                        row[index++] = (byte) pixel;
                    }
                }
                for (var copy = 0; copy < factor; copy++) {
                    deflater.write(row);
                }
            }
        }
        return compressed.toByteArray();
    }

    private static void chunk(final ByteArrayOutputStream png, final String type, final byte[] content)
            throws IOException {
        final var out = new DataOutputStream(png);
        final var typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(content.length);
        out.write(typeBytes);
        out.write(content);
        final var crc = new CRC32();
        crc.update(typeBytes);
        crc.update(content);
        out.writeInt((int) crc.getValue());
    }
}
