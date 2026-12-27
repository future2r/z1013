package name.ulbricht.z1013.files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.InflaterInputStream;

import org.junit.jupiter.api.Test;

final class PngTest {

    @Test
    void enlargedPixelsAreWrittenAsRgbRows() throws IOException {
        final var png = Png.encode(new int[] {0xFF102030, 0xFFA0B0C0}, 2, 1, 2);
        assertArrayEquals(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'},
                Arrays.copyOf(png, 8));
        final var in = new DataInputStream(new ByteArrayInputStream(png, 8, png.length - 8));
        // IHDR: 4 × 2 pixels, 8-bit RGB
        assertEquals(13, in.readInt());
        assertEquals(0x49484452, in.readInt());
        assertEquals(4, in.readInt());
        assertEquals(2, in.readInt());
        assertEquals(8, in.readByte());
        assertEquals(2, in.readByte());
        in.skipNBytes(3 + 4);
        // IDAT: two equal rows, each a filter byte and four pixels
        final var length = in.readInt();
        assertEquals(0x49444154, in.readInt());
        final var compressed = in.readNBytes(length);
        final var raw = new ByteArrayOutputStream();
        try (var inflater = new InflaterInputStream(new ByteArrayInputStream(compressed))) {
            inflater.transferTo(raw);
        }
        final byte[] row = {0, 0x10, 0x20, 0x30, 0x10, 0x20, 0x30, (byte) 0xA0, (byte) 0xB0, (byte) 0xC0, (byte) 0xA0,
            (byte) 0xB0, (byte) 0xC0};
        final var expected = new byte[row.length * 2];
        System.arraycopy(row, 0, expected, 0, row.length);
        System.arraycopy(row, 0, expected, row.length, row.length);
        assertArrayEquals(expected, raw.toByteArray());
    }
}
