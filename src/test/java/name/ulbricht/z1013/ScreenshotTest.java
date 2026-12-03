package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import org.junit.jupiter.api.Test;

/// Writes the Z1013 screen as PNG, to look at it without opening a window:
/// `mvnw test -Dtest=ScreenshotTest -Dscreenshot=<file>`. Without the property the test is skipped.
final class ScreenshotTest {

    private static final long ONE_SECOND = 2_000_000;

    @Test
    void monitorScreen() throws IOException {
        final var file = System.getProperty("screenshot");
        assumeTrue(file != null && !file.isBlank(), "no -Dscreenshot=<file>");

        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        computer.run(ONE_SECOND);
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        computer.copyVideoRam(videoRam);
        final var pixels = new int[Display.SIZE * Display.SIZE];
        new Display(Rom.charset()).render(videoRam, pixels, Phosphor.GREEN);
        writePng(Path.of(file), pixels, Display.SIZE, Display.SIZE);
    }

    // A minimal PNG encoder: 8-bit RGB, no filter
    private static void writePng(final Path file, final int[] argb, final int width, final int height)
            throws IOException {
        final var raw = new ByteArrayOutputStream();
        try (var deflater = new DeflaterOutputStream(raw)) {
            for (var y = 0; y < height; y++) {
                deflater.write(0);
                for (var x = 0; x < width; x++) {
                    final var pixel = argb[y * width + x];
                    deflater.write(pixel >> 16);
                    deflater.write(pixel >> 8);
                    deflater.write(pixel);
                }
            }
        }
        final var header = new ByteArrayOutputStream();
        final var data = new DataOutputStream(header);
        data.writeInt(width);
        data.writeInt(height);
        data.write(new byte[] {8, 2, 0, 0, 0});

        final var png = new ByteArrayOutputStream();
        png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        chunk(png, "IHDR", header.toByteArray());
        chunk(png, "IDAT", raw.toByteArray());
        chunk(png, "IEND", new byte[0]);
        final var parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, png.toByteArray());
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
