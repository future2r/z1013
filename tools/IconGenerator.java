import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import javax.imageio.ImageIO;

/// Draws the application icon: a corner of the Z1013 board, beige with traces and black chips,
/// with the red reset key in front.
///
/// Run from the project root with `java tools/IconGenerator.java`. Every size is drawn on its own
/// with Java2D: small sizes leave out the traces and the pins and make the key larger.
public final class IconGenerator {

    private static final Path WINDOW_ICONS = Path.of("src/main/resources/name/ulbricht/z1013/ui/icons");
    private static final Path WINDOWS_ICON = Path.of("src/packaging/windows/z1013.ico");
    private static final Path LINUX_ICON = Path.of("src/packaging/linux/z1013.png");
    private static final Path MACOS_ICON = Path.of("src/packaging/macos/z1013.icns");

    private static final int[] WINDOW_SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};
    private static final int[] ICO_SIZES = {16, 20, 24, 32, 40, 48, 64, 256};
    private static final int[] ICNS_SIZES = {16, 32, 64, 128, 256, 512, 1024};
    private static final String[] ICNS_TYPES = {"icp4", "icp5", "icp6", "ic07", "ic08", "ic09", "ic10"};
    private static final int LINUX_SIZE = 256;

    // The colours of the board and the reset key on the work surface
    private static final Color BOARD = new Color(0xD6CD9E);
    private static final Color BOARD_EDGE = new Color(0xA99F6C);
    private static final Color TRACE = new Color(0xB4A971);
    private static final Color PAD = new Color(0xC9CDD1);
    private static final Color CHIP = new Color(0x1C1C1C);
    private static final Color CHIP_TOP = new Color(0x2E2E2E);
    private static final Color PIN = new Color(0xB7BBBF);
    private static final Color SHADOW = new Color(0, 0, 0, 0x55);
    private static final Color KEY_FRAME = new Color(0x8F8F8A);
    private static final Color KEY_RIM = new Color(0xBDBDB7);
    private static final Color KEY_LIGHT = new Color(0xF0443F);
    private static final Color KEY_DARK = new Color(0x9E1612);
    private static final Color KEY_SHINE = new Color(255, 255, 255, 0x50);

    private IconGenerator() {
    }

    /// Writes all icon files; existing files are overwritten.
    ///
    /// @param args not used
    /// @throws IOException if a file cannot be written
    public static void main(final String[] args) throws IOException {
        for (final var size : WINDOW_SIZES) {
            writePng(WINDOW_ICONS.resolve("app-" + size + ".png"), size);
        }
        writeIco(WINDOWS_ICON, ICO_SIZES);
        writePng(LINUX_ICON, LINUX_SIZE);
        writeIcns(MACOS_ICON);
    }

    private static void draw(final Graphics2D g, final int size) {
        final var small = size <= 32;
        final var detailed = size >= 64;
        final double s = size;

        // The board
        final var inset = s * 0.03;
        final var corner = s * 0.22;
        final var board = new RoundRectangle2D.Double(inset, inset, s - 2 * inset, s - 2 * inset, corner, corner);
        g.setColor(BOARD);
        g.fill(board);
        final var clip = g.getClip();
        g.clip(board);

        // Traces with pads, running from the chips to the edges
        if (!small) {
            final var width = (float) Math.max(1, s * 0.022);
            g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(TRACE);
            for (var i = 0; i < (detailed ? 4 : 2); i++) {
                final var x = s * (0.2 + i * (detailed ? 0.1 : 0.2));
                g.draw(new Line2D.Double(x, s * 0.34, x, s * 0.46));
                pad(g, x, s * 0.46, s);
            }
            for (var i = 0; i < (detailed ? 3 : 2); i++) {
                final var y = s * (0.62 + i * (detailed ? 0.06 : 0.1));
                g.draw(new Line2D.Double(0, y, s * 0.55, y));
            }
            for (var i = 0; i < (detailed ? 3 : 1); i++) {
                final var x = s * (0.72 + i * 0.08);
                g.draw(new Line2D.Double(x, s * 0.05, x, s * 0.42));
                pad(g, x, s * 0.42, s);
            }
        }

        // The chips: a long one at the top (the CPU) and a short one at the left
        chip(g, s * 0.1, s * 0.12, s * 0.56, s * 0.22, detailed ? 12 : small ? 0 : 6, s);
        chip(g, s * 0.1, s * 0.56, s * 0.3, small ? s * 0.18 : s * 0.22, detailed ? 6 : small ? 0 : 3, s);
        g.setClip(clip);
        g.setColor(BOARD_EDGE);
        g.setStroke(new BasicStroke((float) Math.max(1, s * 0.012)));
        g.draw(board);

        // The reset key: a grey frame with the red cap, lit from the top left
        final var keySize = small ? s * 0.5 : s * 0.42;
        final var keyX = s * 0.9 - keySize;
        final var keyY = s * 0.9 - keySize;
        final var round = keySize * 0.2;
        g.setColor(SHADOW);
        g.fill(new RoundRectangle2D.Double(keyX + s * 0.02, keyY + s * 0.035, keySize, keySize, round, round));
        g.setColor(KEY_FRAME);
        g.fill(new RoundRectangle2D.Double(keyX, keyY, keySize, keySize, round, round));
        final var rim = Math.max(1, keySize * 0.04);
        g.setColor(KEY_RIM);
        g.fill(new RoundRectangle2D.Double(keyX + rim, keyY + rim, keySize - 2 * rim, keySize - 2 * rim, round,
                round));
        final var border = keySize * 0.16;
        final var cap = keySize - 2 * border;
        g.setPaint(new GradientPaint((float) (keyX + border), (float) (keyY + border), KEY_LIGHT,
                (float) (keyX + border + cap), (float) (keyY + border + cap), KEY_DARK));
        g.fill(new RoundRectangle2D.Double(keyX + border, keyY + border, cap, cap, round * 0.8, round * 0.8));
        if (!small) {
            g.setColor(KEY_SHINE);
            g.fill(new Ellipse2D.Double(keyX + border + cap * 0.12, keyY + border + cap * 0.1, cap * 0.45,
                    cap * 0.25));
        }
    }

    private static void pad(final Graphics2D g, final double x, final double y, final double s) {
        final var radius = s * 0.025;
        final var paint = g.getPaint();
        g.setColor(PAD);
        g.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
        g.setPaint(paint);
    }

    /// Draws a chip with its pins on the long sides.
    private static void chip(final Graphics2D g, final double x, final double y, final double width,
            final double height, final int pins, final double s) {
        final var pin = height * 0.14;
        if (pins > 0) {
            g.setColor(PIN);
            final var step = width / pins;
            for (var i = 0; i < pins; i++) {
                final var px = x + i * step + step * 0.3;
                g.fill(new Rectangle2D.Double(px, y - pin, step * 0.4, height + 2 * pin));
            }
        }
        g.setColor(CHIP);
        g.fill(new Rectangle2D.Double(x, y, width, height));
        g.setColor(CHIP_TOP);
        final var edge = Math.max(1, s * 0.015);
        g.fill(new Rectangle2D.Double(x + edge, y + edge, width - 2 * edge, height - 2 * edge));
        if (pins > 0) {
            // The notch at pin 1
            g.setColor(CHIP);
            final var notch = height * 0.36;
            final var clip = g.getClip();
            g.clip(new Rectangle2D.Double(x, y, width, height));
            g.fill(new Ellipse2D.Double(x - notch / 2, y + (height - notch) / 2, notch, notch));
            g.setClip(clip);
        }
    }

    private static byte[] render(final int size) throws IOException {
        final var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final var g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        draw(g, size);
        g.dispose();
        final var bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }

    private static void writePng(final Path file, final int size) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, render(size));
    }

    /// Writes a Windows icon whose entries are PNG images (supported since Windows Vista).
    private static void writeIco(final Path file, final int... sizes) throws IOException {
        final var pngs = new ArrayList<byte[]>();
        for (final var size : sizes) {
            pngs.add(render(size));
        }
        final var headerSize = 6 + 16 * sizes.length;
        final var total = headerSize + pngs.stream().mapToInt(png -> png.length).sum();
        final var buffer = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        var offset = headerSize;
        for (var i = 0; i < sizes.length; i++) {
            final var dimension = (byte) (sizes[i] >= 256 ? 0 : sizes[i]);
            buffer.put(dimension).put(dimension).put((byte) 0).put((byte) 0);
            buffer.putShort((short) 1).putShort((short) 32);
            buffer.putInt(pngs.get(i).length).putInt(offset);
            offset += pngs.get(i).length;
        }
        pngs.forEach(buffer::put);
        Files.createDirectories(file.getParent());
        Files.write(file, buffer.array());
    }

    /// Writes a macOS icon whose entries are PNG images.
    private static void writeIcns(final Path file) throws IOException {
        final var entries = new ByteArrayOutputStream();
        for (var i = 0; i < ICNS_SIZES.length; i++) {
            final var png = render(ICNS_SIZES[i]);
            entries.write(ICNS_TYPES[i].getBytes(StandardCharsets.US_ASCII));
            entries.write(ByteBuffer.allocate(4).putInt(8 + png.length).array());
            entries.write(png);
        }
        final var icns = new ByteArrayOutputStream();
        icns.write("icns".getBytes(StandardCharsets.US_ASCII));
        icns.write(ByteBuffer.allocate(4).putInt(8 + entries.size()).array());
        entries.writeTo(icns);
        Files.createDirectories(file.getParent());
        Files.write(file, icns.toByteArray());
    }
}
